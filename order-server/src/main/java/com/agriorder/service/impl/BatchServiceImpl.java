package com.agriorder.service.impl;

import com.agriorder.common.PageResult;
import com.agriorder.common.ProductBatchStatus;
import com.agriorder.common.UserContext;
import com.agriorder.dto.InboundDTO;
import com.agriorder.entity.Product;
import com.agriorder.entity.ProductBatch;
import com.agriorder.exception.BusinessException;
import com.agriorder.integration.TraceService;
import com.agriorder.mapper.ProductBatchMapper;
import com.agriorder.mapper.ProductMapper;
import com.agriorder.service.BatchService;
import com.agriorder.service.NotificationService;
import com.agriorder.vo.BatchVO;
import com.agriorder.vo.SourceVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchServiceImpl implements BatchService {

    /** 溯源平台批次状态：已召回（跨系统销售禁令） */
    private static final String SOURCE_STATUS_RECALLED = "RECALLED";

    private final ProductBatchMapper batchMapper;
    private final ProductMapper productMapper;
    private final TraceService traceService;
    private final NotificationService notificationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long inbound(InboundDTO dto) {
        Product product = productMapper.selectById(dto.getProductId());
        if (product == null) {
            throw BusinessException.notFound("商品不存在");
        }
        if (!"ADMIN".equals(UserContext.getRole())
                && !product.getProducerId().equals(UserContext.getUserId())) {
            throw BusinessException.forbidden("只能为本商户的商品入库");
        }

        String code = dto.getTraceCode().trim().toUpperCase();
        if (code.length() != 17) {
            throw BusinessException.badRequest("溯源码应为 17 位，请核对包装上的溯源码");
        }
        if (batchMapper.selectCount(Wrappers.<ProductBatch>lambdaQuery()
                .eq(ProductBatch::getTraceCode, code)) > 0) {
            throw BusinessException.conflict("该溯源码已入库，请勿重复登记");
        }

        LocalDate produceDate = LocalDate.now();
        String sourceBatchNo = null;
        String batchStatus = ProductBatchStatus.PENDING;
        SourceVO source = traceService.query(code);
        if (source.isAvailable()) {
            // 已召回批次不允许入库：召回是跨系统的销售禁令
            if (SOURCE_STATUS_RECALLED.equals(source.getStatus())) {
                throw BusinessException.conflict("该溯源码对应批次已被召回，禁止入库销售");
            }
            // 溯源码与商品必须对应（兼容规格括号后缀差异，同时阻止跨品混用）
            if (!productMatches(source.getProductName(), product.getProductName())) {
                throw BusinessException.badRequest("溯源码对应产品为「" + source.getProductName()
                        + "」，与所选商品「" + product.getProductName() + "」不一致");
            }
            produceDate = source.getProduceDate() == null ? LocalDate.now() : source.getProduceDate();
            sourceBatchNo = source.getBatchNo();
            batchStatus = ProductBatchStatus.NORMAL;
            log.info("入库校验溯源成功: {} / {}", code, source.getProductName());
        } else if ("NOT_FOUND".equals(source.getErrorType())) {
            throw BusinessException.badRequest("溯源码不存在，请核对后重试");
        } else {
            // 溯源服务不可用时只能降级为「待核验」，不计入可售库存
            log.warn("溯源服务不可用，批次降级为待核验: {} ({})", code, source.getMessage());
        }

        LocalDate expireDate = dto.getExpireDate() != null
                ? dto.getExpireDate() : produceDate.plusDays(30);
        if (!expireDate.isAfter(produceDate)) {
            throw BusinessException.badRequest("保质期截止日期必须晚于生产日期");
        }

        ProductBatch batch = new ProductBatch();
        batch.setProductId(product.getId());
        batch.setTraceCode(code);
        batch.setSourceBatchNo(sourceBatchNo);
        batch.setInboundQuantity(dto.getInboundQuantity());
        batch.setRemainQuantity(dto.getInboundQuantity());
        batch.setProduceDate(produceDate);
        batch.setExpireDate(expireDate);
        batch.setInboundTime(LocalDateTime.now());
        batch.setStatus(batchStatus);
        batchMapper.insert(batch);

        if (ProductBatchStatus.NORMAL.equals(batchStatus)) {
            productMapper.restoreStock(product.getId(), dto.getInboundQuantity());
        }
        traceService.evict(code);
        log.info("入库完成: product={}, code={}, qty={}, status={}", product.getId(), code,
                dto.getInboundQuantity(), batchStatus);
        return batch.getId();
    }

    @Override
    public PageResult<BatchVO> page(int pageNum, int pageSize, String keyword, Long productId, String status) {
        Long merchantId = "MERCHANT".equals(UserContext.getRole()) ? UserContext.getUserId() : null;
        IPage<BatchVO> page = batchMapper.selectVoPage(new Page<>(pageNum, pageSize),
                keyword, productId, merchantId, status);
        page.getRecords().forEach(this::fillStatusName);
        return PageResult.of(page);
    }

    @Override
    public List<BatchVO> availableByProduct(Long productId) {
        List<BatchVO> list = batchMapper.selectAvailableByProduct(productId);
        list.forEach(this::fillStatusName);
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, String status) {
        ProductBatch batch = batchMapper.selectById(id);
        if (batch == null) {
            throw BusinessException.notFound("批次不存在");
        }
        Product product = productMapper.selectById(batch.getProductId());
        if (!"ADMIN".equals(UserContext.getRole())
                && (product == null || !product.getProducerId().equals(UserContext.getUserId()))) {
            throw BusinessException.forbidden("只能操作本商户的批次");
        }
        if (!List.of(ProductBatchStatus.NORMAL, ProductBatchStatus.SOLD_OUT,
                ProductBatchStatus.OFF).contains(status)) {
            throw BusinessException.badRequest("批次状态不合法");
        }
        if (status.equals(batch.getStatus())) {
            return;
        }
        // 待核验批次必须由管理员确认来源后才能转为可售，商户不能自己放行
        if (ProductBatchStatus.PENDING.equals(batch.getStatus())
                && ProductBatchStatus.NORMAL.equals(status)
                && !"ADMIN".equals(UserContext.getRole())) {
            throw BusinessException.forbidden("待核验批次需管理员确认来源后才能上架");
        }
        if (ProductBatchStatus.NORMAL.equals(status)) {
            if (batch.getExpireDate() != null && batch.getExpireDate().isBefore(LocalDate.now())) {
                throw BusinessException.conflict("批次已过期，不能上架销售");
            }
            if (batch.getRemainQuantity() == null || batch.getRemainQuantity() <= 0) {
                throw BusinessException.conflict("批次余量为 0，不能恢复为在售状态");
            }
            // 重新核验溯源状态，严禁把溯源已召回的批次重新上架
            if (batch.getTraceCode() != null && !batch.getTraceCode().isBlank()) {
                traceService.evict(batch.getTraceCode());
                SourceVO source = traceService.query(batch.getTraceCode());
                if (source.isAvailable() && SOURCE_STATUS_RECALLED.equals(source.getStatus())) {
                    throw BusinessException.conflict("该溯源码对应批次已在溯源平台召回，禁止恢复上架");
                }
            }
        }

        String oldStatus = batch.getStatus();
        ProductBatch update = new ProductBatch();
        update.setId(id);
        update.setStatus(status);
        batchMapper.updateById(update);

        int remain = batch.getRemainQuantity() == null ? 0 : batch.getRemainQuantity();
        if (remain > 0) {
            boolean wasAvailable = ProductBatchStatus.NORMAL.equals(oldStatus);
            boolean nowAvailable = ProductBatchStatus.NORMAL.equals(status);
            if (!wasAvailable && nowAvailable) {
                productMapper.restoreStock(batch.getProductId(), remain);
                log.info("批次上架/放行并同步库存: id={}, traceCode={}, +{}", id, batch.getTraceCode(), remain);
            } else if (wasAvailable && !nowAvailable) {
                productMapper.reduceStockFloorZero(batch.getProductId(), remain);
                log.info("批次下架/冻结并同步库存: id={}, traceCode={}, -{}", id, batch.getTraceCode(), remain);
            }
        }
    }

    private void fillStatusName(BatchVO vo) {
        vo.setStatusName(ProductBatchStatus.labelOf(vo.getStatus()));
    }

    static boolean productMatches(String sourceName, String localName) {
        if (sourceName == null || localName == null) {
            return true;
        }
        String a = normalizeProductName(sourceName);
        String b = normalizeProductName(localName);
        return a.equals(b) || a.contains(b) || b.contains(a);
    }

    private static String normalizeProductName(String name) {
        return name.trim().replaceAll("[（(][^）)]*[）)]", "").replaceAll("\\s+", "");
    }

    @Override
    public int syncRecalledBatches(int limit) {
        int max = Math.max(1, Math.min(limit, 200));
        List<ProductBatch> batches = batchMapper.selectList(Wrappers.<ProductBatch>lambdaQuery()
                .eq(ProductBatch::getStatus, ProductBatchStatus.NORMAL)
                .isNotNull(ProductBatch::getTraceCode)
                .orderByAsc(ProductBatch::getId)
                .last("LIMIT " + max));
        int frozen = 0;
        for (ProductBatch batch : batches) {
            traceService.evict(batch.getTraceCode());
            SourceVO source = traceService.query(batch.getTraceCode());
            if (!source.isAvailable()) {
                continue;
            }
            boolean recalled = SOURCE_STATUS_RECALLED.equals(source.getStatus());
            boolean expired = batch.getExpireDate() != null
                    && batch.getExpireDate().isBefore(LocalDate.now());
            if (!recalled && !expired) {
                continue;
            }
            ProductBatch update = new ProductBatch();
            update.setId(batch.getId());
            update.setStatus(ProductBatchStatus.OFF);
            batchMapper.updateById(update);

            int remain = batch.getRemainQuantity() == null ? 0 : batch.getRemainQuantity();
            if (remain > 0) {
                productMapper.reduceStockFloorZero(batch.getProductId(), remain);
            }
            Product product = productMapper.selectById(batch.getProductId());
            if (product != null && product.getProducerId() != null) {
                String reason = recalled ? "溯源平台已召回" : "批次已过保质期";
                notificationService.notify(product.getProducerId(),
                        recalled ? "跨系统召回冻结预警" : "批次过期自动下架",
                        "商品「" + product.getProductName() + "」批次 " + batch.getTraceCode()
                                + " 因" + reason + "已自动冻结下架，已扣减在售库存 " + remain + "。",
                        "STOCK", batch.getProductId());
            }
            frozen++;
            log.warn("批次{}: traceCode={}, productId={}, deductStock={}",
                    recalled ? "召回冻结" : "过期下架", batch.getTraceCode(), batch.getProductId(), remain);
        }
        if (frozen > 0) {
            log.warn("召回对账完成：检查 {} 个在售批次，冻结 {} 个", batches.size(), frozen);
        }
        return frozen;
    }
}
