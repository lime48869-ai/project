package com.agriorder.service.impl;

import com.agriorder.common.DeliveryMode;
import com.agriorder.common.OrderStatus;
import com.agriorder.common.UserContext;
import com.agriorder.entity.DeliveryTask;
import com.agriorder.entity.OrderStatusLog;
import com.agriorder.entity.SaleOrder;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.DeliveryTaskMapper;
import com.agriorder.mapper.OrderStatusLogMapper;
import com.agriorder.mapper.SaleOrderMapper;
import com.agriorder.service.DeliveryService;
import com.agriorder.service.NotificationService;
import com.agriorder.service.OrderService;
import com.agriorder.utils.PrivacyUtils;
import com.agriorder.vo.TaskVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryTaskMapper taskMapper;
    private final SaleOrderMapper orderMapper;
    private final OrderStatusLogMapper logMapper;
    private final NotificationService notificationService;
    private final OrderService orderService;

    @Override
    public List<TaskVO> tasks(String status, String keyword) {
        String role = UserContext.getRole();
        Long me = UserContext.getUserId();
        List<TaskVO> list;
        if ("RIDER".equals(role)) {
            if ("PENDING".equals(status)) {
                // 任务池：待接单
                list = taskMapper.selectVoList("PENDING", null, keyword);
            } else if (status != null && !status.isBlank()) {
                list = taskMapper.selectVoList(status, me, keyword);
            } else {
                list = new ArrayList<>(taskMapper.selectVoList(null, me, keyword));
                list.addAll(taskMapper.selectVoList("PENDING", null, keyword));
            }
        } else {
            list = taskMapper.selectVoList(status, null, keyword);
        }
        list.forEach(this::decorate);
        list.sort(Comparator.comparing(TaskVO::getId).reversed());
        return list;
    }

    @Override
    public List<TaskVO> myTasks() {
        List<TaskVO> list = taskMapper.selectVoList(null, UserContext.getUserId(), null);
        list.forEach(this::decorate);
        return list;
    }

    /**
     * 骑手在任务池里只能看到脱敏后的收货信息，接单后才下发完整地址与电话，
     * 防止未接单就批量收集学生住址。
     */
    private void decorate(TaskVO t) {
        t.setStatusName(statusName(t.getStatus()));
        t.setDeliveryModeName(DeliveryMode.labelOf(t.getDeliveryMode()));
        String role = UserContext.getRole();
        boolean notMine = "RIDER".equals(role)
                && (t.getRiderId() == null || !t.getRiderId().equals(UserContext.getUserId()));
        boolean merchantMasked = "MERCHANT".equals(role)
                && !DeliveryMode.isMerchant(t.getDeliveryMode());
        if (notMine) {
            t.setReceiverName(PrivacyUtils.maskName(t.getReceiverName()));
            t.setReceiverPhone(PrivacyUtils.maskPhone(t.getReceiverPhone()));
            t.setReceiverAddress(PrivacyUtils.maskAddress(t.getReceiverAddress()));
        } else if (merchantMasked) {
            t.setReceiverName(PrivacyUtils.maskName(t.getReceiverName()));
            t.setReceiverPhone(PrivacyUtils.maskPhone(t.getReceiverPhone()));
            t.setReceiverAddress(null);
        }
    }

    @Override
    public TaskVO byOrder(Long orderId) {
        SaleOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            return null;
        }
        TaskVO vo = taskMapper.selectVoByOrderId(orderId);
        String role = UserContext.getRole();
        Long me = UserContext.getUserId();
        boolean allowed = "ADMIN".equals(role)
                || ("STUDENT".equals(role) && order.getStudentId().equals(me))
                || ("MERCHANT".equals(role) && order.getMerchantId().equals(me))
                || ("RIDER".equals(role) && vo != null && me.equals(vo.getRiderId()));
        if (!allowed) {
            throw BusinessException.forbidden("无权查看该配送任务");
        }
        if (vo != null) {
            decorate(vo);
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void claim(Long taskId) {
        DeliveryTask task = requireTask(taskId);
        if (!"PENDING".equals(task.getStatus()) || task.getRiderId() != null) {
            throw BusinessException.conflict("该任务已被接单");
        }
        SaleOrder order = orderMapper.selectById(task.getOrderId());
        if (order == null) {
            throw BusinessException.notFound("订单不存在");
        }
        if (!OrderStatus.STOCKED.getCode().equals(order.getStatus())) {
            throw BusinessException.conflict("订单当前状态不允许接单");
        }
        if (DeliveryMode.isMerchant(order.getDeliveryMode())) {
            throw BusinessException.conflict("该订单为商家自配送，不进入骑手任务池");
        }

        // 条件接单：多个骑手同时点击时，只有一个人能写入成功，
        // 其余人影响行数为 0，直接失败而不是覆盖对方的归属
        int claimed = taskMapper.claimIfPending(taskId, UserContext.getUserId(), LocalDateTime.now());
        if (claimed == 0) {
            throw BusinessException.conflict("该任务已被其他骑手接单");
        }
        // 再争取订单状态转换权：失败则整个事务回滚，任务重新回到待接单
        int moved = orderMapper.updateStatusIfMatch(order.getId(),
                OrderStatus.STOCKED.getCode(), OrderStatus.DELIVERING.getCode());
        if (moved == 0) {
            throw BusinessException.conflict("订单状态已变更，接单失败");
        }
        writeLog(order.getId(), "STOCKED", "DELIVERING", "CLAIM", "骑手接单，配送中");

        notificationService.notify(order.getStudentId(), "骑手已接单",
                "订单 " + order.getOrderNo() + " 配送中，请保持电话畅通。", "DELIVERY", order.getId());
        log.info("骑手接单: order={}, rider={}", order.getOrderNo(), UserContext.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void complete(Long taskId) {
        DeliveryTask task = requireOwnTask(taskId);
        if (!"CLAIMED".equals(task.getStatus())) {
            throw BusinessException.conflict("只有配送中的任务可以完成");
        }
        orderService.sign(task.getOrderId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long taskId, String reason) {
        DeliveryTask task = requireOwnTask(taskId);
        if (!"CLAIMED".equals(task.getStatus())) {
            throw BusinessException.conflict("只有配送中的任务可以登记拒收");
        }
        orderService.reject(task.getOrderId(), reason);
    }

    private DeliveryTask requireTask(Long taskId) {
        DeliveryTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw BusinessException.notFound("配送任务不存在");
        }
        return task;
    }

    private DeliveryTask requireOwnTask(Long taskId) {
        DeliveryTask task = requireTask(taskId);
        if (!UserContext.getUserId().equals(task.getRiderId())) {
            throw BusinessException.forbidden("只能操作自己接单的任务");
        }
        return task;
    }

    private void writeLog(Long orderId, String from, String to, String action, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperatorId(UserContext.getUserId());
        log.setAction(action);
        log.setRemark(remark);
        logMapper.insert(log);
    }

    private String statusName(String status) {
        return switch (status == null ? "" : status) {
            case "PENDING" -> "待接单";
            case "CLAIMED" -> "配送中";
            case "DELIVERED" -> "已送达";
            case "REJECTED" -> "已拒收";
            default -> status;
        };
    }
}
