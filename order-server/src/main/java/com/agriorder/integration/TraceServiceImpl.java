package com.agriorder.integration;

import com.agriorder.entity.TraceQueryLog;
import com.agriorder.exception.BusinessException;
import com.agriorder.integration.dto.TraceApiResponse;
import com.agriorder.mapper.TraceQueryLogMapper;
import com.agriorder.vo.SourceVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 溯源对接实现：
 * 1. 命中本地缓存（默认 5 分钟，返回副本不污染缓存，上限 500 条防内存泄漏）；
 * 2. 调用失败/超时 → 返回降级结果，不影响下单主流程；
 * 3. 每次真实调用写 trace_query_log 留痕；
 * 4. 下单前摘要（queryPreview）脱敏溯源码与操作人；
 * 5. 已购订单签发与 agri-trace 兼容的 HMAC-SHA256 短期票据，支持一键跨站查看官方档案。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TraceServiceImpl implements TraceService {

    private static final int MAX_CACHE_SIZE = 500;

    private final TraceClient traceClient;
    private final TraceProperties properties;
    private final TraceQueryLogMapper logMapper;

    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    @Override
    public SourceVO query(String traceCode) {
        String code = normalize(traceCode);
        SourceVO vo = new SourceVO();
        vo.setTraceCode(code);

        if (!properties.isEnabled()) {
            vo.setMessage("溯源服务未启用");
            vo.setErrorType("UNAVAILABLE");
            return vo;
        }

        long now = System.currentTimeMillis();
        CacheEntry entry = cache.get(code);
        if (entry != null && entry.expireAt > now) {
            SourceVO copy = copyOf(entry.value);
            copy.setCached(true);
            return copy;
        }
        if (entry != null) {
            cache.remove(code);
        }

        long start = System.currentTimeMillis();
        try {
            TraceApiResponse resp = traceClient.query(code);
            long cost = System.currentTimeMillis() - start;
            if (resp == null) {
                return degrade(vo, code, cost, "溯源服务返回空响应", "UNAVAILABLE");
            }
            if (resp.getCode() != 200 || resp.getData() == null) {
                String msg = resp.getMessage() == null ? "未查询到该溯源码" : resp.getMessage();
                String type = resp.getCode() == 404 ? "NOT_FOUND" : "UNAVAILABLE";
                return degrade(vo, code, cost, msg, type);
            }
            SourceVO result = convert(resp.getData());
            result.setAvailable(true);
            result.setCostMs(cost);
            result.setCached(false);
            putCache(code, result, now + properties.getCacheTtlSeconds() * 1000);
            writeLog(code, true, (int) cost, null);
            return copyOf(result);
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - start;
            log.warn("溯源服务调用失败: code={}, err={}", code, e.getMessage());
            return degrade(vo, code, cost, "溯源服务暂不可用，请稍后再试", "UNAVAILABLE");
        }
    }

    @Override
    public SourceVO queryPreview(String traceCode) {
        SourceVO full = query(traceCode);
        if (!full.isAvailable()) {
            full.setTraceCode(maskTraceCode(full.getTraceCode()));
            full.setPreviewOnly(true);
            return full;
        }
        SourceVO preview = new SourceVO();
        preview.setAvailable(true);
        preview.setPreviewOnly(true);
        preview.setTraceCode(maskTraceCode(full.getTraceCode()));
        preview.setCostMs(full.getCostMs());
        preview.setCached(full.isCached());
        preview.setBatchNo(full.getBatchNo());
        preview.setProductName(full.getProductName());
        preview.setSpec(full.getSpec());
        preview.setCategoryName(full.getCategoryName());
        preview.setCoverUrl(full.getCoverUrl());
        preview.setDescription(full.getDescription());
        preview.setBaseName(full.getBaseName());
        preview.setBaseLocation(full.getBaseLocation());
        preview.setProducerOrg(full.getProducerOrg());
        preview.setProduceDate(full.getProduceDate());
        preview.setQuantity(full.getQuantity());
        preview.setUnit(full.getUnit());
        preview.setCurrentStage(full.getCurrentStage());
        preview.setCurrentStageName(full.getCurrentStageName());
        preview.setStatus(full.getStatus());
        preview.setStatusName(full.getStatusName());

        // 仅保留脱敏后的环节节点概览与质检结论（不暴露操作人姓名、具体物流单号）
        for (SourceVO.RecordItem r : full.getRecords()) {
            SourceVO.RecordItem item = new SourceVO.RecordItem();
            item.setStageType(r.getStageType());
            item.setStageName(r.getStageName());
            item.setTitle(r.getTitle());
            item.setRecordTime(r.getRecordTime());
            item.setLocation(r.getLocation());
            preview.getRecords().add(item);
        }
        for (SourceVO.InspectionItem i : full.getInspections()) {
            SourceVO.InspectionItem item = new SourceVO.InspectionItem();
            item.setInspectItem(i.getInspectItem());
            item.setResult(i.getResult());
            item.setResultName(i.getResultName());
            item.setInspectDate(i.getInspectDate());
            preview.getInspections().add(item);
        }
        return preview;
    }

    @Override
    public Map<String, Object> issueJumpTicket(String traceCode) {
        String code = normalize(traceCode);
        String secret = properties.getAccessSecret();
        if (secret == null || secret.isBlank()) {
            throw BusinessException.badRequest("未配置跨系统溯源密钥，无法签发跳转凭证");
        }
        long ttl = Math.max(60, properties.getTicketTtlSeconds());
        long expire = System.currentTimeMillis() / 1000 + ttl;
        String ticket = expire + "." + signHmac(code + "|" + expire, secret);
        String webBase = properties.getPublicWebUrl() == null
                ? "http://localhost:5173" : properties.getPublicWebUrl().replaceAll("/+$", "");
        String traceUrl = webBase + "/trace/" + code + "?ticket=" + ticket;

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("traceCode", code);
        res.put("ticket", ticket);
        res.put("expiresInSeconds", ttl);
        res.put("traceUrl", traceUrl);
        return res;
    }

    @Override
    public void evict(String traceCode) {
        cache.remove(normalize(traceCode));
    }

    private void putCache(String code, SourceVO value, long expireAt) {
        if (cache.size() >= MAX_CACHE_SIZE) {
            long now = System.currentTimeMillis();
            cache.entrySet().removeIf(e -> e.getValue().expireAt <= now);
            if (cache.size() >= MAX_CACHE_SIZE) {
                cache.clear();
            }
        }
        cache.put(code, new CacheEntry(value, expireAt));
    }

    private SourceVO copyOf(SourceVO src) {
        SourceVO copy = new SourceVO();
        copy.setAvailable(src.isAvailable());
        copy.setTraceCode(src.getTraceCode());
        copy.setMessage(src.getMessage());
        copy.setErrorType(src.getErrorType());
        copy.setCostMs(src.getCostMs());
        copy.setCached(src.isCached());
        copy.setPreviewOnly(src.isPreviewOnly());
        copy.setBatchNo(src.getBatchNo());
        copy.setProductName(src.getProductName());
        copy.setSpec(src.getSpec());
        copy.setCategoryName(src.getCategoryName());
        copy.setCoverUrl(src.getCoverUrl());
        copy.setDescription(src.getDescription());
        copy.setBaseName(src.getBaseName());
        copy.setBaseLocation(src.getBaseLocation());
        copy.setProducerOrg(src.getProducerOrg());
        copy.setProduceDate(src.getProduceDate());
        copy.setQuantity(src.getQuantity());
        copy.setUnit(src.getUnit());
        copy.setCurrentStage(src.getCurrentStage());
        copy.setCurrentStageName(src.getCurrentStageName());
        copy.setStatus(src.getStatus());
        copy.setStatusName(src.getStatusName());
        copy.setRecords(List.copyOf(src.getRecords()));
        copy.setInspections(List.copyOf(src.getInspections()));
        copy.setLogistics(List.copyOf(src.getLogistics()));
        return copy;
    }

    static String maskTraceCode(String code) {
        if (code == null || code.length() < 10) {
            return code == null ? "" : "****";
        }
        return code.substring(0, 6) + "*******" + code.substring(code.length() - 4);
    }

    static String signHmac(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("票据签名失败", e);
        }
    }

    private SourceVO degrade(SourceVO vo, String code, long cost, String message, String errorType) {
        vo.setAvailable(false);
        vo.setMessage(message);
        vo.setErrorType(errorType);
        vo.setCostMs(cost);
        writeLog(code, false, (int) cost, message);
        return vo;
    }

    private void writeLog(String code, boolean success, int costMs, String error) {
        try {
            TraceQueryLog record = new TraceQueryLog();
            record.setTraceCode(code);
            record.setSuccess(success ? 1 : 0);
            record.setCostMs(costMs);
            record.setErrorMessage(error == null ? null
                    : error.substring(0, Math.min(error.length(), 240)));
            record.setCreatedAt(LocalDateTime.now());
            logMapper.insert(record);
        } catch (Exception e) {
            log.debug("写溯源调用日志失败: {}", e.getMessage());
        }
    }

    private String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }

    private SourceVO convert(TraceApiResponse.TraceData d) {
        SourceVO vo = new SourceVO();
        vo.setTraceCode(d.getTraceCode());
        vo.setBatchNo(d.getBatchNo());
        vo.setProductName(d.getProductName());
        vo.setSpec(d.getSpec());
        vo.setCategoryName(d.getCategoryName());
        vo.setCoverUrl(d.getCoverUrl());
        vo.setDescription(d.getDescription());
        vo.setBaseName(d.getBaseName());
        vo.setBaseLocation(d.getBaseLocation());
        vo.setProducerOrg(d.getProducerOrg());
        vo.setProduceDate(parseDate(d.getProduceDate()));
        vo.setQuantity(d.getQuantity());
        vo.setUnit(d.getUnit());
        vo.setCurrentStage(d.getCurrentStage());
        vo.setCurrentStageName(d.getCurrentStageName());
        vo.setStatus(d.getStatus());
        vo.setStatusName(d.getStatusName());

        List<TraceApiResponse.Record> records = d.getRecords();
        if (records != null) {
            for (TraceApiResponse.Record r : records) {
                SourceVO.RecordItem item = new SourceVO.RecordItem();
                item.setStageType(r.getStageType());
                item.setStageName(r.getStageName());
                item.setTitle(r.getTitle());
                item.setContent(r.getContent());
                item.setOperatorName(r.getOperatorName());
                item.setRecordTime(r.getRecordTime());
                item.setLocation(r.getLocation());
                item.setImageUrls(r.getImageUrls());
                vo.getRecords().add(item);
            }
        }
        List<TraceApiResponse.Inspection> inspections = d.getInspections();
        if (inspections != null) {
            for (TraceApiResponse.Inspection i : inspections) {
                SourceVO.InspectionItem item = new SourceVO.InspectionItem();
                item.setInspectItem(i.getInspectItem());
                item.setResult(i.getResult());
                item.setResultName(i.getResultName());
                item.setInspectorName(i.getInspectorName());
                item.setInspectDate(i.getInspectDate());
                item.setRemark(i.getRemark());
                vo.getInspections().add(item);
            }
        }
        List<TraceApiResponse.Logistics> logistics = d.getLogistics();
        if (logistics != null) {
            for (TraceApiResponse.Logistics l : logistics) {
                SourceVO.LogisticsItem item = new SourceVO.LogisticsItem();
                item.setCarrier(l.getCarrier());
                item.setTrackingNo(l.getTrackingNo());
                item.setFromLocation(l.getFromLocation());
                item.setToLocation(l.getToLocation());
                item.setShipTime(l.getShipTime());
                item.setReceiveTime(l.getReceiveTime());
                item.setStatusName(l.getStatusName());
                vo.getLogistics().add(item);
            }
        }
        return vo;
    }

    private LocalDate parseDate(String s) {
        try {
            return s == null || s.isBlank() ? null : LocalDate.parse(s.substring(0, 10));
        } catch (Exception e) {
            return null;
        }
    }

    private record CacheEntry(SourceVO value, long expireAt) {
    }
}
