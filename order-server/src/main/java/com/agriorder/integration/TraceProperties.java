package com.agriorder.integration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 溯源平台对接配置（环境变量注入，不硬编码）
 */
@Data
@Component
@ConfigurationProperties(prefix = "integration.trace")
public class TraceProperties {

    private boolean enabled = true;
    private String baseUrl = "http://localhost:18080";
    private int connectTimeoutMs = 2000;
    private int readTimeoutMs = 5000;
    private long cacheTtlSeconds = 300;

    /** 与溯源平台共享的服务密钥，用于内部查询与签发购买凭证票据 */
    private String accessSecret = "agri-trace-order-2026";

    /** 溯源平台前端对外地址，用于跨系统一键跳转完整溯源档案 */
    private String publicWebUrl = "http://localhost:5173";

    /** 购买凭证票据有效期（秒），默认 5 分钟 */
    private long ticketTtlSeconds = 300;
}
