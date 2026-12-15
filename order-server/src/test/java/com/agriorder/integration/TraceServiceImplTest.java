package com.agriorder.integration;

import com.agriorder.integration.dto.TraceApiResponse;
import com.agriorder.mapper.TraceQueryLogMapper;
import com.agriorder.vo.SourceVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("跨系统溯源客户端缓存、降级、摘要脱敏与票据签发测试")
class TraceServiceImplTest {

    @Mock private TraceClient traceClient;
    @Mock private TraceQueryLogMapper logMapper;

    private TraceProperties props;
    private TraceServiceImpl service;

    @BeforeEach
    void setUp() {
        props = new TraceProperties();
        props.setEnabled(true);
        props.setCacheTtlSeconds(300);
        props.setAccessSecret("agri-trace-order-2026");
        props.setPublicWebUrl("http://localhost:5173");
        props.setTicketTtlSeconds(300);
        service = new TraceServiceImpl(traceClient, props, logMapper);
    }

    @Test
    @DisplayName("命中缓存返回独立副本且不重复调用远程接口")
    void cachesSuccessfulResponseWithoutMutatingFirstResult() {
        TraceApiResponse resp = buildOkResponse("GZ202609180001231");
        when(traceClient.query("GZ202609180001231")).thenReturn(resp);

        SourceVO first = service.query("GZ202609180001231");
        SourceVO second = service.query("GZ202609180001231");

        assertTrue(first.isAvailable());
        assertFalse(first.isCached());
        assertTrue(second.isCached());
        assertEquals("/products/kiwi.jpg", second.getCoverUrl());
        verify(traceClient, times(1)).query("GZ202609180001231");
        verify(logMapper, times(1)).insert(any());
    }

    @Test
    @DisplayName("远程超时或异常时平滑降级不抛 500")
    void degradesGracefullyOnFailure() {
        when(traceClient.query("GZ202609180001231")).thenThrow(new RuntimeException("connection refused"));

        SourceVO vo = service.query("GZ202609180001231");

        assertFalse(vo.isAvailable());
        assertEquals("UNAVAILABLE", vo.getErrorType());
        verify(logMapper).insert(any());
    }

    @Test
    @DisplayName("下单前摘要视图脱敏溯源码与操作人姓名")
    void previewMasksCodeAndOperators() {
        when(traceClient.query("GZ202609180001231")).thenReturn(buildOkResponse("GZ202609180001231"));

        SourceVO preview = service.queryPreview("GZ202609180001231");

        assertTrue(preview.isAvailable());
        assertTrue(preview.isPreviewOnly());
        assertEquals("GZ2026*******1231", preview.getTraceCode());
        assertNull(preview.getRecords().get(0).getOperatorName());
        assertTrue(preview.getLogistics().isEmpty());
    }

    @Test
    @DisplayName("签发的跨站 HMAC 票据格式与签名与 agri-trace 验签一致")
    void issuesValidCrossSystemTicket() {
        Map<String, Object> result = service.issueJumpTicket("gz202609180001231");
        String ticket = (String) result.get("ticket");
        String url = (String) result.get("traceUrl");

        assertNotNull(ticket);
        String[] parts = ticket.split("\\.");
        assertEquals(2, parts.length);
        assertEquals(TraceServiceImpl.signHmac("GZ202609180001231|" + parts[0], "agri-trace-order-2026"), parts[1]);
        assertTrue(url.startsWith("http://localhost:5173/trace/GZ202609180001231?ticket="));
    }

    private TraceApiResponse buildOkResponse(String code) {
        TraceApiResponse.Record rec = new TraceApiResponse.Record();
        rec.setStageType("PLANTED");
        rec.setStageName("种植");
        rec.setTitle("修文定植");
        rec.setOperatorName("张建国");
        rec.setLocation("修文县谷堡镇");
        rec.setRecordTime("2026-08-04 09:20:00");

        TraceApiResponse.Logistics log = new TraceApiResponse.Logistics();
        log.setCarrier("京东冷链");
        log.setTrackingNo("JD7700013701");

        TraceApiResponse.TraceData data = new TraceApiResponse.TraceData();
        data.setTraceCode(code);
        data.setBatchNo("BT20260918-123");
        data.setProductName("修文贵长猕猴桃");
        data.setCoverUrl("/products/kiwi.jpg");
        data.setStatus("FINISHED");
        data.setStatusName("已完结");
        data.setRecords(List.of(rec));
        data.setInspections(List.of());
        data.setLogistics(List.of(log));

        TraceApiResponse resp = new TraceApiResponse();
        resp.setCode(200);
        resp.setData(data);
        return resp;
    }
}
