package com.agriorder.integration;

import com.agriorder.vo.SourceVO;

import java.util.Map;

/**
 * 对内溯源服务：缓存 + 降级 + 调用留痕 + 下单前摘要 + 跨站票据签发
 */
public interface TraceService {

    /**
     * 查询溯源码对应的来源履历；服务不可用时返回 available=false，不抛异常
     */
    SourceVO query(String traceCode);

    /**
     * 下单前产地与质检摘要（脱敏溯源码与操作人，符合涂层防盗刷设计）
     */
    SourceVO queryPreview(String traceCode);

    /**
     * 为已验证订单归属的用户签发溯源平台短期 HMAC 票据（5 分钟有效）
     */
    Map<String, Object> issueJumpTicket(String traceCode);

    /** 清除某溯源码缓存（入库/补录后调用） */
    void evict(String traceCode);
}
