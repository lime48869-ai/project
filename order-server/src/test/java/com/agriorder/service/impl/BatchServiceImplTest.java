package com.agriorder.service.impl;

import com.agriorder.common.ProductBatchStatus;
import com.agriorder.common.UserContext;
import com.agriorder.dto.InboundDTO;
import com.agriorder.entity.Product;
import com.agriorder.entity.ProductBatch;
import com.agriorder.exception.BusinessException;
import com.agriorder.integration.TraceService;
import com.agriorder.mapper.ProductBatchMapper;
import com.agriorder.mapper.ProductMapper;
import com.agriorder.service.NotificationService;
import com.agriorder.vo.SourceVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("批次入库校验、召回对账冻结与库存守恒测试")
class BatchServiceImplTest {

    @Mock private ProductBatchMapper batchMapper;
    @Mock private ProductMapper productMapper;
    @Mock private TraceService traceService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private BatchServiceImpl service;

    @BeforeEach
    void setUp() {
        UserContext.set(new UserContext.LoginUser(1L, "admin", "ADMIN"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    @DisplayName("溯源已召回批次严禁入库销售")
    void recalledTraceCodeBlockedOnInbound() {
        Product p = new Product();
        p.setId(5L);
        p.setProductName("遵义朝天椒（鲜椒）");
        p.setProducerId(3L);
        when(productMapper.selectById(5L)).thenReturn(p);
        when(batchMapper.selectCount(any())).thenReturn(0L);

        SourceVO recalled = new SourceVO();
        recalled.setAvailable(true);
        recalled.setStatus("RECALLED");
        recalled.setProductName("遵义朝天椒（鲜椒）");
        when(traceService.query("GZ202610080000344")).thenReturn(recalled);

        InboundDTO dto = new InboundDTO();
        dto.setProductId(5L);
        dto.setTraceCode("GZ202610080000344");
        dto.setInboundQuantity(50);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.inbound(dto));
        assertEquals(409, ex.getCode());
    }

    @Test
    @DisplayName("召回对账冻结批次时同步扣减商品在售库存并通知商户")
    void recallSyncFreezesBatchAndReducesStock() {
        ProductBatch batch = new ProductBatch();
        batch.setId(10L);
        batch.setProductId(5L);
        batch.setTraceCode("GZ202610080000344");
        batch.setRemainQuantity(40);
        batch.setStatus(ProductBatchStatus.NORMAL);
        batch.setExpireDate(LocalDate.now().plusDays(30));

        Product product = new Product();
        product.setId(5L);
        product.setProductName("遵义朝天椒（鲜椒）");
        product.setProducerId(3L);

        SourceVO recalled = new SourceVO();
        recalled.setAvailable(true);
        recalled.setStatus("RECALLED");

        when(batchMapper.selectList(any())).thenReturn(List.of(batch));
        when(traceService.query("GZ202610080000344")).thenReturn(recalled);
        when(productMapper.selectById(5L)).thenReturn(product);

        int frozen = service.syncRecalledBatches(100);

        assertEquals(1, frozen);
        verify(batchMapper).updateById(argThat(b -> ProductBatchStatus.OFF.equals(b.getStatus())));
        verify(productMapper).reduceStockFloorZero(5L, 40);
        verify(notificationService).notify(eq(3L), contains("召回"), anyString(), eq("STOCK"), eq(5L));
    }

    @Test
    @DisplayName("在售批次下架时扣减商品库存，保持库存与可售批次余量一致")
    void turningBatchOffDeductsProductStock() {
        ProductBatch batch = new ProductBatch();
        batch.setId(1L);
        batch.setProductId(1L);
        batch.setRemainQuantity(25);
        batch.setStatus(ProductBatchStatus.NORMAL);

        Product product = new Product();
        product.setId(1L);
        product.setProducerId(2L);

        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(productMapper.selectById(1L)).thenReturn(product);

        service.updateStatus(1L, ProductBatchStatus.OFF);

        verify(productMapper).reduceStockFloorZero(1L, 25);
    }
}
