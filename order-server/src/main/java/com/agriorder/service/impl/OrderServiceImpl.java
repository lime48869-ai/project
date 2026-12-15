package com.agriorder.service.impl;

import com.agriorder.common.DeliveryMode;
import com.agriorder.common.OrderStatus;
import com.agriorder.common.PageResult;
import com.agriorder.common.UserContext;
import com.agriorder.dto.OrderCreateDTO;
import com.agriorder.dto.OrderQuery;
import com.agriorder.entity.*;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.*;
import com.agriorder.service.NotificationService;
import com.agriorder.service.OrderService;
import com.agriorder.utils.OrderNoUtils;
import com.agriorder.utils.PrivacyUtils;
import com.agriorder.vo.*;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 订单核心：下单拆单 + 状态机 + 库存/批次条件扣减 + 状态日志
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final SaleOrderMapper orderMapper;
    private final SaleOrderItemMapper itemMapper;
    private final OrderStatusLogMapper logMapper;
    private final PaymentRecordMapper paymentMapper;
    private final DeliveryTaskMapper taskMapper;
    private final ProductMapper productMapper;
    private final ProductBatchMapper batchMapper;
    private final UserAddressMapper addressMapper;
    private final CartItemMapper cartMapper;
    private final ProductReviewMapper reviewMapper;
    private final NotificationService notificationService;
    private final OrderNoUtils orderNoUtils;

    // ------------------------------------------------------------------
    // 下单
    // ------------------------------------------------------------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<OrderVO> create(OrderCreateDTO dto) {
        Long studentId = UserContext.getUserId();
        UserAddress address = addressMapper.selectById(dto.getAddressId());
        if (address == null) {
            throw BusinessException.notFound("收货地址不存在");
        }
        if (!address.getStudentId().equals(studentId)) {
            throw BusinessException.forbidden("只能使用自己的收货地址");
        }

        // 1. 确定购买清单（直接购买 or 购物车已勾选）
        List<CartItem> cartItems = new ArrayList<>();
        Map<Long, Integer> demand = new LinkedHashMap<>();
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (OrderCreateDTO.BuyItem item : dto.getItems()) {
                mergeDemand(demand, item.getProductId(), item.getQuantity());
            }
        } else {
            cartItems = cartMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                    .eq(CartItem::getStudentId, studentId)
                    .eq(CartItem::getSelected, 1));
            if (cartItems.isEmpty()) {
                throw BusinessException.badRequest("购物车没有已勾选的商品");
            }
            if (cartItems.size() > OrderCreateDTO.MAX_ITEM_LINES) {
                throw BusinessException.badRequest(
                        "单次下单商品种类不能超过 " + OrderCreateDTO.MAX_ITEM_LINES + " 种");
            }
            for (CartItem c : cartItems) {
                mergeDemand(demand, c.getProductId(), c.getQuantity());
            }
        }

        // 2. 加载商品并按商户分组（一个商户一张订单）
        Map<Long, List<Product>> byMerchant = new LinkedHashMap<>();
        Map<Long, Product> products = new HashMap<>();
        for (Map.Entry<Long, Integer> e : demand.entrySet()) {
            Product p = productMapper.selectById(e.getKey());
            if (p == null) {
                throw BusinessException.notFound("商品不存在（id=" + e.getKey() + "）");
            }
            if (p.getStatus() != null && p.getStatus() == 1) {
                throw BusinessException.conflict("商品「" + p.getProductName() + "」已下架");
            }
            if (p.getStock() == null || p.getStock() < e.getValue()) {
                throw BusinessException.conflict("商品「" + p.getProductName() + "」库存不足");
            }
            products.put(p.getId(), p);
            byMerchant.computeIfAbsent(p.getProducerId(), k -> new ArrayList<>()).add(p);
        }

        // 3. 逐商户建单
        List<OrderVO> created = new ArrayList<>();
        for (Map.Entry<Long, List<Product>> group : byMerchant.entrySet()) {
            Long merchantId = group.getKey();
            BigDecimal total = BigDecimal.ZERO;
            List<SaleOrderItem> items = new ArrayList<>();

            for (Product p : group.getValue()) {
                int qty = demand.get(p.getId());

                // 3.1 选批次（FIFO：入库时间最早且余量足够）
                List<BatchVO> batches = batchMapper.selectAvailableByProduct(p.getId());
                BatchVO picked = batches.stream()
                        .filter(b -> b.getRemainQuantity() != null && b.getRemainQuantity() >= qty)
                        .findFirst()
                        .orElseThrow(() -> BusinessException.conflict(
                                "商品「" + p.getProductName() + "」可用批次余量不足，请调整数量"));

                // 3.2 条件扣减：商品库存 + 批次余量（任一失败整体回滚）
                if (productMapper.deductStock(p.getId(), qty) == 0) {
                    throw BusinessException.conflict("商品「" + p.getProductName() + "」库存不足");
                }
                if (batchMapper.deductRemain(picked.getId(), qty) == 0) {
                    throw BusinessException.conflict("商品「" + p.getProductName() + "」批次余量不足");
                }

                BigDecimal subtotal = p.getPrice().multiply(BigDecimal.valueOf(qty));
                total = total.add(subtotal);

                SaleOrderItem item = new SaleOrderItem();
                item.setProductId(p.getId());
                item.setProductName(p.getProductName());
                item.setPrice(p.getPrice());
                item.setQuantity(qty);
                item.setSubtotal(subtotal);
                item.setProductBatchId(picked.getId());
                item.setTraceCode(picked.getTraceCode());
                items.add(item);
            }

            SaleOrder order = new SaleOrder();
            order.setOrderNo(orderNoUtils.orderNo());
            order.setStudentId(studentId);
            order.setMerchantId(merchantId);
            order.setTotalAmount(total);
            order.setStatus(OrderStatus.CREATED.getCode());
            order.setReceiverName(address.getReceiverName());
            order.setReceiverPhone(address.getReceiverPhone());
            order.setReceiverAddress(address.getAddress());
            order.setRemark(dto.getRemark());
            orderMapper.insert(order);

            for (SaleOrderItem item : items) {
                item.setOrderId(order.getId());
                itemMapper.insert(item);
            }
            writeLog(order.getId(), null, OrderStatus.CREATED, "CREATE", "学生提交订单", studentId);
            notificationService.notify(merchantId, "新订单待支付",
                    "订单 " + order.getOrderNo() + " 已生成，等待学生支付。", "ORDER", order.getId());
            created.add(toVO(orderMapper.selectVoById(order.getId())));
        }

        // 4. 清理已下单的购物车条目
        if (!cartItems.isEmpty()) {
            cartMapper.deleteBatchIds(cartItems.stream().map(CartItem::getId).toList());
        }
        log.info("下单成功: student={}, orders={}", studentId, created.size());
        return created;
    }

    // ------------------------------------------------------------------
    // 查询
    // ------------------------------------------------------------------

    @Override
    public PageResult<OrderVO> page(OrderQuery query) {
        String role = UserContext.getRole();
        Long me = UserContext.getUserId();
        if ("STUDENT".equals(role)) {
            query.setStudentId(me);
        } else if ("MERCHANT".equals(role)) {
            query.setMerchantId(me);
            // 商户搜索只匹配订单号，避免用姓名反查学生
            query.setHideReceiver(true);
        } else if ("RIDER".equals(role)) {
            // 骑手只能看自己已接单的订单，不能遍历全平台订单
            query.setRiderId(me);
        }
        IPage<OrderVO> page = orderMapper.selectVoPage(
                new Page<>(query.getPageNum(), query.getPageSize()), query);
        page.getRecords().forEach(this::decorate);
        return PageResult.of(page);
    }

    @Override
    public boolean ownsTraceCode(String traceCode) {
        if (traceCode == null || traceCode.isBlank()) {
            return false;
        }
        String code = traceCode.trim().toUpperCase();
        String role = UserContext.getRole();
        Long me = UserContext.getUserId();
        return switch (role == null ? "" : role) {
            case "ADMIN" -> itemMapper.countByTraceCode(code, null, null, null) > 0
                    || batchMapper.countByTraceCodeAndMerchant(code, null) > 0;
            case "STUDENT" -> itemMapper.countByTraceCode(code, me, null, null) > 0;
            case "MERCHANT" -> itemMapper.countByTraceCode(code, null, me, null) > 0
                    || batchMapper.countByTraceCodeAndMerchant(code, me) > 0;
            case "RIDER" -> itemMapper.countByTraceCode(code, null, null, me) > 0;
            default -> false;
        };
    }

    @Override
    public OrderDetailVO detail(Long id) {
        SaleOrder order = requireOrder(id);
        checkViewPermission(order);

        OrderDetailVO vo = new OrderDetailVO();
        OrderVO base = orderMapper.selectVoById(id);
        copyBase(base, vo);
        vo.setItems(itemMapper.selectVoByOrderId(id));

        List<StatusLogVO> logs = logMapper.selectVoByOrderId(id);
        logs.forEach(l -> {
            l.setFromStatusName(l.getFromStatus() == null ? "—" : OrderStatus.labelOf(l.getFromStatus()));
            l.setToStatusName(OrderStatus.labelOf(l.getToStatus()));
            l.setActionName(actionName(l.getAction()));
        });
        maskLogOperators(logs);
        vo.setLogs(logs);

        List<PaymentVO> payments = paymentMapper.selectVoByOrderId(id);
        payments.forEach(p -> p.setTypeName("PAY".equals(p.getType()) ? "支付" : "退款"));
        if (!payments.isEmpty()) {
            vo.setPayment(payments.get(payments.size() - 1));
        }
        TaskVO task = taskMapper.selectVoByOrderId(id);
        if (task != null) {
            task.setStatusName(taskStatusName(task.getStatus()));
            task.setDeliveryModeName(DeliveryMode.labelOf(task.getDeliveryMode()));
            // 配送任务里也带收货快照，商户视角同样要脱敏，否则会绕过上面的处理
            if ("MERCHANT".equals(UserContext.getRole())
                    && !DeliveryMode.isMerchant(task.getDeliveryMode())) {
                task.setReceiverName(PrivacyUtils.maskName(task.getReceiverName()));
                task.setReceiverPhone(PrivacyUtils.maskPhone(task.getReceiverPhone()));
                task.setReceiverAddress(null);
            }
            vo.setTask(task);
        }
        vo.setReviewed(reviewMapper.selectCount(Wrappers.<ProductReview>lambdaQuery()
                .eq(ProductReview::getOrderId, id)) > 0);
        return vo;
    }

    // ------------------------------------------------------------------
    // 状态流转
    // ------------------------------------------------------------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long id) {
        SaleOrder order = requireOrder(id);
        if (!order.getStudentId().equals(UserContext.getUserId())) {
            throw BusinessException.forbidden("只能支付自己的订单");
        }
        transit(order, OrderStatus.PAID, "PAY", "模拟支付成功");
        orderMapper.markPaid(order.getId(), LocalDateTime.now());

        PaymentRecord payment = new PaymentRecord();
        payment.setPayNo(orderNoUtils.payNo("PAY"));
        payment.setOrderId(id);
        payment.setType("PAY");
        payment.setPayMethod("MOCK");
        payment.setAmount(order.getTotalAmount());
        payment.setStatus("SUCCESS");
        payment.setPaidTime(LocalDateTime.now());
        payment.setRemark("模拟支付");
        paymentMapper.insert(payment);

        notificationService.notify(order.getMerchantId(), "订单已支付",
                "订单 " + order.getOrderNo() + " 已支付，请及时备货。", "ORDER", id);
        log.info("订单支付: {} amount={}", order.getOrderNo(), order.getTotalAmount());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, String reason) {
        SaleOrder order = requireOrder(id);
        OrderStatus current = OrderStatus.of(order.getStatus());
        Long me = UserContext.getUserId();
        String role = UserContext.getRole();

        if (current == OrderStatus.CREATED) {
            if (!order.getStudentId().equals(me)) {
                throw BusinessException.forbidden("只能取消自己的订单");
            }
        } else if (current == OrderStatus.PAID) {
            boolean merchant = order.getMerchantId().equals(me) || "ADMIN".equals(role);
            if (!merchant) {
                throw BusinessException.forbidden("已支付订单只能由商户以缺货为由取消");
            }
        } else if (current == OrderStatus.STOCKED) {
            // 仅商家自配送、且尚未发车时允许取消；平台配送订单已进入骑手任务池，不可撤单
            boolean selfDelivery = DeliveryMode.isMerchant(order.getDeliveryMode());
            boolean owner = order.getMerchantId().equals(me) || "ADMIN".equals(role);
            if (!selfDelivery || !owner) {
                throw BusinessException.conflict("订单已进入配送环节，不能取消");
            }
        } else {
            throw BusinessException.conflict("当前状态（" + current.getLabel() + "）不允许取消");
        }

        // 先争取状态转换权，再回补库存：并发取消时只有一个事务能把状态改成 CANCELLED，
        // 另一个会因影响行数为 0 抛错，库存不会被重复释放
        transit(order, OrderStatus.CANCELLED, "CANCEL",
                reason == null || reason.isBlank()
                        ? (current == OrderStatus.CREATED ? "学生主动取消" : "商户缺货取消")
                        : reason);
        restoreStock(order.getId());

        if (current != OrderStatus.CREATED) {
            refund(order, current == OrderStatus.STOCKED ? "自配送取消退款" : "缺货退款");
            notificationService.notify(order.getStudentId(), "订单取消退款",
                    "订单 " + order.getOrderNo() + " 已取消，款项已原路退回。", "STOCK", id);
        } else {
            notificationService.notify(order.getMerchantId(), "订单已取消",
                    "订单 " + order.getOrderNo() + " 已被学生取消。", "ORDER", id);
        }
        log.info("订单取消: {} {} -> CANCELLED", order.getOrderNo(), current);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stock(Long id, String deliveryMode) {
        SaleOrder order = requireOrder(id);
        if (!order.getMerchantId().equals(UserContext.getUserId())
                && !"ADMIN".equals(UserContext.getRole())) {
            throw BusinessException.forbidden("只能备货本商户的订单");
        }
        DeliveryMode mode = DeliveryMode.of(deliveryMode);

        transit(order, OrderStatus.STOCKED, "STOCK", mode == DeliveryMode.MERCHANT
                ? "商户备货完成，选择商家自配送"
                : "商户备货完成，已推送骑手平台");

        // 记录配送方式：自配送不生成骑手任务，订单不会进入任务池
        SaleOrder update = new SaleOrder();
        update.setId(id);
        update.setDeliveryMode(mode.getCode());
        orderMapper.updateById(update);
        order.setDeliveryMode(mode.getCode());

        if (mode == DeliveryMode.PLATFORM) {
            DeliveryTask task = new DeliveryTask();
            task.setOrderId(id);
            task.setStatus("PENDING");
            taskMapper.insert(task);
        }

        notificationService.notify(order.getStudentId(), "商户已备货",
                mode == DeliveryMode.MERCHANT
                        ? "订单 " + order.getOrderNo() + " 已备货，将由商家自行配送。"
                        : "订单 " + order.getOrderNo() + " 已备货，等待骑手接单。",
                "ORDER", id);
        log.info("订单备货: {} mode={}", order.getOrderNo(), mode.getCode());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deliver(Long id) {
        SaleOrder order = requireOrder(id);
        if (!order.getMerchantId().equals(UserContext.getUserId())
                && !"ADMIN".equals(UserContext.getRole())) {
            throw BusinessException.forbidden("只能操作本商户的订单");
        }
        if (!DeliveryMode.isMerchant(order.getDeliveryMode())) {
            throw BusinessException.conflict("该订单为平台配送，由骑手接单，商户无需发车");
        }
        transit(order, OrderStatus.DELIVERING, "DELIVER", "商家自配送出发");

        notificationService.notify(order.getStudentId(), "商家已出发",
                "订单 " + order.getOrderNo() + " 由商家自配送，请保持电话畅通。", "DELIVERY", id);
        log.info("商家自配送发车: {}", order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sign(Long id) {
        SaleOrder order = requireOrder(id);
        Long riderId = riderOf(order.getId());
        boolean selfDelivery = DeliveryMode.isMerchant(order.getDeliveryMode());
        boolean allowed = order.getStudentId().equals(UserContext.getUserId())
                || "ADMIN".equals(UserContext.getRole())
                || (riderId != null && riderId.equals(UserContext.getUserId()))
                // 商家自配送由商户自己确认送达
                || (selfDelivery && order.getMerchantId().equals(UserContext.getUserId()));
        if (!allowed) {
            throw BusinessException.forbidden("无权签收该订单");
        }
        transit(order, OrderStatus.SIGNED, "SIGN", "已送达并签收");
        orderMapper.markFinished(order.getId(), LocalDateTime.now());

        DeliveryTask task = taskMapper.selectOne(Wrappers.<DeliveryTask>lambdaQuery()
                .eq(DeliveryTask::getOrderId, id));
        if (task != null) {
            taskMapper.markDelivered(task.getId(), LocalDateTime.now());
        }
        // 签收后累计销量
        for (OrderItemVO item : itemMapper.selectVoByOrderId(id)) {
            productMapper.increaseSales(item.getProductId(), item.getQuantity());
        }
        notificationService.notify(order.getStudentId(), "订单已签收",
                "订单 " + order.getOrderNo() + " 已签收，欢迎评价。", "ORDER", id);
        log.info("订单签收: {}", order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, String reason) {
        SaleOrder order = requireOrder(id);
        Long riderId = riderOf(id);
        boolean allowed = "ADMIN".equals(UserContext.getRole())
                || order.getStudentId().equals(UserContext.getUserId())
                || (riderId != null && riderId.equals(UserContext.getUserId()));
        if (!allowed) {
            throw BusinessException.forbidden("无权登记拒收");
        }
        if (!OrderStatus.DELIVERING.getCode().equals(order.getStatus())) {
            throw BusinessException.conflict("只有配送中的订单可以拒收");
        }

        // 先转换状态，成功后再回补：并发拒收/取消只有一个事务能生效
        transit(order, OrderStatus.REJECTED, "REJECT",
                reason == null || reason.isBlank() ? "学生拒收" : reason);
        restoreStock(id);

        DeliveryTask task = taskMapper.selectOne(Wrappers.<DeliveryTask>lambdaQuery()
                .eq(DeliveryTask::getOrderId, id));
        if (task != null) {
            task.setStatus("REJECTED");
            task.setDeliverTime(LocalDateTime.now());
            task.setRemark(reason);
            taskMapper.updateById(task);
        }

        // 拒收后自动退款（REJECTED → REFUNDED）：同样用条件更新，
        // 避免并发路径下写出两笔退款流水
        if (orderMapper.updateStatusIfMatch(id, OrderStatus.REJECTED.getCode(),
                OrderStatus.REFUNDED.getCode()) == 0) {
            throw BusinessException.conflict("订单状态已变更，退款处理失败");
        }
        orderMapper.markFinished(id, LocalDateTime.now());
        writeLog(id, OrderStatus.REJECTED, OrderStatus.REFUNDED, "REFUND", "系统自动退款并回补库存",
                UserContext.getUserId());
        refund(orderMapper.selectById(id), "拒收退款");

        notificationService.notify(order.getStudentId(), "退款到账",
                "订单 " + order.getOrderNo() + " 拒收退款已完成。", "ORDER", id);
        notificationService.notify(order.getMerchantId(), "订单被拒收",
                "订单 " + order.getOrderNo() + " 被拒收，库存已回补。", "ORDER", id);
        log.warn("订单拒收并退款: {} reason={}", order.getOrderNo(), reason);
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    /**
     * 合并同一商品的购买数量。
     * 原先用 {@code Integer::sum} 合并：两行各 2147483647 相加会回绕成 -2，
     * 负数能通过库存校验，随后进入 deductStock 的 {@code stock - (-2)} 反而增加库存，
     * 并算出负金额。这里先做溢出检测，再按业务上限拦截。
     */
    private void mergeDemand(Map<Long, Integer> demand, Long productId, Integer quantity) {
        if (productId == null) {
            throw BusinessException.badRequest("商品不能为空");
        }
        if (quantity == null || quantity < 1) {
            throw BusinessException.badRequest("购买数量必须大于 0");
        }
        if (quantity > OrderCreateDTO.MAX_ITEM_QUANTITY) {
            throw BusinessException.badRequest(
                    "单个商品购买数量不能超过 " + OrderCreateDTO.MAX_ITEM_QUANTITY);
        }
        int merged;
        try {
            merged = Math.addExact(demand.getOrDefault(productId, 0), quantity);
        } catch (ArithmeticException e) {
            throw BusinessException.badRequest("购买数量超出允许范围");
        }
        if (merged > OrderCreateDTO.MAX_ITEM_QUANTITY) {
            throw BusinessException.badRequest(
                    "同一商品购买数量合计不能超过 " + OrderCreateDTO.MAX_ITEM_QUANTITY);
        }
        demand.put(productId, merged);
    }

    private SaleOrder requireOrder(Long id) {
        SaleOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw BusinessException.notFound("订单不存在");
        }
        return order;
    }

    private void checkViewPermission(SaleOrder order) {
        String role = UserContext.getRole();
        Long me = UserContext.getUserId();
        if ("ADMIN".equals(role)) {
            return;
        }
        if ("STUDENT".equals(role) && order.getStudentId().equals(me)) {
            return;
        }
        if ("MERCHANT".equals(role) && order.getMerchantId().equals(me)) {
            return;
        }
        if ("RIDER".equals(role)) {
            // 骑手只有接单后才能查看订单详情，任务池阶段不暴露收货信息
            DeliveryTask task = taskMapper.selectOne(Wrappers.<DeliveryTask>lambdaQuery()
                    .eq(DeliveryTask::getOrderId, order.getId()));
            if (task != null && me.equals(task.getRiderId())) {
                return;
            }
        }
        throw BusinessException.forbidden("无权查看该订单");
    }

    /** 状态机校验 + 条件更新 + 写日志 */
    private void transit(SaleOrder order, OrderStatus target, String action, String remark) {
        OrderStatus current = OrderStatus.of(order.getStatus());
        if (!current.canTransitionTo(target)) {
            throw BusinessException.conflict("当前状态（" + current.getLabel()
                    + "）不允许该操作，目标状态：" + target.getLabel());
        }
        // 状态机判断只是「乐观」判断，真正的并发控制在这里：
        // 只有数据库里仍是 current 时更新才会生效，否则说明别的事务已经流转过。
        int rows = orderMapper.updateStatusIfMatch(order.getId(), current.getCode(), target.getCode());
        if (rows == 0) {
            throw BusinessException.conflict("订单状态已变更，请刷新后重试");
        }
        order.setStatus(target.getCode());
        writeLog(order.getId(), current, target, action, remark, UserContext.getUserId());
    }

    private void writeLog(Long orderId, OrderStatus from, OrderStatus to, String action,
                          String remark, Long operatorId) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(from == null ? null : from.getCode());
        log.setToStatus(to.getCode());
        log.setOperatorId(operatorId);
        log.setAction(action);
        log.setRemark(remark);
        logMapper.insert(log);
    }

    /** 回补商品库存与批次余量 */
    private void restoreStock(Long orderId) {
        for (OrderItemVO item : itemMapper.selectVoByOrderId(orderId)) {
            productMapper.restoreStock(item.getProductId(), item.getQuantity());
            if (item.getProductBatchId() != null) {
                int rows = batchMapper.restoreRemain(item.getProductBatchId(), item.getQuantity());
                if (rows == 0) {
                    // 批次已过期、已冻结或超出入库量时回补会被拒绝：记录异常供对账，
                    // 不回滚订单取消，避免用户因为库存异常无法取消订单
                    log.warn("批次余量回补被拒绝: batchId={}, qty={}（批次可能已过期、冻结或账本不平）",
                            item.getProductBatchId(), item.getQuantity());
                }
            }
        }
    }

    private void refund(SaleOrder order, String remark) {
        PaymentRecord refund = new PaymentRecord();
        refund.setPayNo(orderNoUtils.payNo("REFUND"));
        refund.setOrderId(order.getId());
        refund.setType("REFUND");
        refund.setPayMethod("MOCK");
        refund.setAmount(order.getTotalAmount());
        refund.setStatus("SUCCESS");
        refund.setPaidTime(LocalDateTime.now());
        refund.setRemark(remark);
        paymentMapper.insert(refund);
    }

    private Long riderOf(Long orderId) {
        DeliveryTask task = taskMapper.selectOne(Wrappers.<DeliveryTask>lambdaQuery()
                .eq(DeliveryTask::getOrderId, orderId));
        return task == null ? null : task.getRiderId();
    }

    private void copyBase(OrderVO base, OrderVO vo) {
        vo.setId(base.getId());
        vo.setOrderNo(base.getOrderNo());
        vo.setStudentId(base.getStudentId());
        vo.setStudentName(base.getStudentName());
        vo.setMerchantId(base.getMerchantId());
        vo.setMerchantName(base.getMerchantName());
        vo.setTotalAmount(base.getTotalAmount());
        vo.setStatus(base.getStatus());
        vo.setStatusName(OrderStatus.labelOf(base.getStatus()));
        vo.setDeliveryMode(base.getDeliveryMode());
        vo.setDeliveryModeName(DeliveryMode.labelOf(base.getDeliveryMode()));
        vo.setItemCount(base.getItemCount());
        vo.setReceiverName(base.getReceiverName());
        vo.setReceiverPhone(base.getReceiverPhone());
        vo.setReceiverAddress(base.getReceiverAddress());
        vo.setRemark(base.getRemark());
        vo.setPaidAt(base.getPaidAt());
        vo.setFinishedAt(base.getFinishedAt());
        vo.setCreatedAt(base.getCreatedAt());
        vo.setActions(actionsOf(base));
        applyPrivacy(vo);
    }

    private OrderVO toVO(OrderVO base) {
        decorate(base);
        return base;
    }

    private void decorate(OrderVO vo) {
        vo.setStatusName(OrderStatus.labelOf(vo.getStatus()));
        vo.setDeliveryModeName(DeliveryMode.labelOf(vo.getDeliveryMode()));
        vo.setActions(actionsOf(vo));
        applyPrivacy(vo);
    }

    /**
     * 收货信息可见范围：
     * <ul>
     *   <li>学生本人 / 管理员：完整</li>
     *   <li>骑手：接单后完整（列表与详情都已按骑手过滤）</li>
     *   <li>商户：仅「商家自配送且订单未终结」时完整，其余一律脱敏，地址不下发</li>
     * </ul>
     */
    private void applyPrivacy(OrderVO vo) {
        String role = UserContext.getRole();
        boolean masked = false;
        if ("MERCHANT".equals(role)) {
            // 下单人（学生账号）对商户一律脱敏，自配送也不例外
            vo.setStudentName(PrivacyUtils.maskName(vo.getStudentName()));
            boolean closed = "CANCELLED".equals(vo.getStatus())
                    || "REFUNDED".equals(vo.getStatus())
                    || "REJECTED".equals(vo.getStatus());
            if (DeliveryMode.isMerchant(vo.getDeliveryMode()) && !closed) {
                // 商家自己送货，必须知道送到哪
                vo.setReceiverMasked(false);
                return;
            }
            vo.setReceiverName(PrivacyUtils.maskName(vo.getReceiverName()));
            vo.setReceiverPhone(PrivacyUtils.maskPhone(vo.getReceiverPhone()));
            // 门牌地址完全不下发，前端显示「平台配送，地址由骑手获取」
            vo.setReceiverAddress(null);
            vo.setStudentName(PrivacyUtils.maskName(vo.getStudentName()));
            masked = true;
        } else if ("RIDER".equals(role)) {
            // 骑手不需要学生账号姓名，只需要收货人
            vo.setStudentName(PrivacyUtils.maskName(vo.getStudentName()));
        }
        vo.setReceiverMasked(masked);
    }

    /** 状态日志操作人：非管理员视角只显示角色，不暴露学生真实姓名 */
    private void maskLogOperators(List<StatusLogVO> logs) {
        if ("ADMIN".equals(UserContext.getRole())) {
            return;
        }
        for (StatusLogVO l : logs) {
            String role = l.getOperatorRole();
            l.setOperatorName(switch (role == null ? "" : role) {
                case "STUDENT" -> "学生";
                case "MERCHANT" -> "商户";
                case "RIDER" -> "骑手";
                case "ADMIN" -> "平台";
                default -> "系统";
            });
        }
    }

    /** 按角色与状态计算可执行动作，前端据此渲染按钮 */
    private List<String> actionsOf(OrderVO vo) {
        List<String> actions = new ArrayList<>();
        String role = UserContext.getRole();
        Long me = UserContext.getUserId();
        String status = vo.getStatus();
        if ("STUDENT".equals(role) && Objects.equals(vo.getStudentId(), me)) {
            if ("CREATED".equals(status)) {
                actions.addAll(List.of("pay", "cancel"));
            } else if ("DELIVERING".equals(status)) {
                actions.addAll(List.of("sign", "reject"));
            } else if ("SIGNED".equals(status)) {
                actions.add("review");
            }
        }
        if ("MERCHANT".equals(role) && Objects.equals(vo.getMerchantId(), me)) {
            if ("PAID".equals(status)) {
                actions.addAll(List.of("stock", "cancel"));
            } else if (DeliveryMode.isMerchant(vo.getDeliveryMode())) {
                // 自配送订单由商户自己发车、自己确认送达；发车前可撤单
                if ("STOCKED".equals(status)) {
                    actions.addAll(List.of("deliver", "cancel"));
                } else if ("DELIVERING".equals(status)) {
                    actions.add("sign");
                }
            }
        }
        if ("RIDER".equals(role) && "DELIVERING".equals(status)) {
            actions.addAll(List.of("sign", "reject"));
        }
        if ("ADMIN".equals(role)) {
            if ("PAID".equals(status)) {
                actions.add("stock");
            } else if (DeliveryMode.isMerchant(vo.getDeliveryMode())) {
                if ("STOCKED".equals(status)) {
                    actions.add("deliver");
                } else if ("DELIVERING".equals(status)) {
                    actions.add("sign");
                }
            }
        }
        return actions;
    }

    private String actionName(String action) {
        return switch (action == null ? "" : action) {
            case "CREATE" -> "创建订单";
            case "PAY" -> "支付";
            case "STOCK" -> "备货";
            case "DELIVER" -> "商家发车";
            case "CLAIM" -> "骑手接单";
            case "SIGN" -> "签收";
            case "CANCEL" -> "取消";
            case "REJECT" -> "拒收";
            case "REFUND" -> "退款";
            default -> action;
        };
    }

    private String taskStatusName(String status) {
        return switch (status == null ? "" : status) {
            case "PENDING" -> "待接单";
            case "CLAIMED" -> "配送中";
            case "DELIVERED" -> "已送达";
            case "REJECTED" -> "已拒收";
            default -> status;
        };
    }
}
