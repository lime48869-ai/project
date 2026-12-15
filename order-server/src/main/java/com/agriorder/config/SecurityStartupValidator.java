package com.agriorder.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 启动期安全配置检查（与溯源平台同构）。
 * 宽松模式只告警，严格模式（SECURITY_STRICT=true）拒绝启动。
 */
@Slf4j
@Component
public class SecurityStartupValidator implements InitializingBean {

    private static final Set<String> DEMO_SECRETS = Set.of(
            "agri-order-campus-platform-secret-key-2026-gz",
            "agri-trace-order-2026",
            "change-me",
            "changeme",
            "123456");

    private static final int MIN_SECRET_LENGTH = 32;

    @Value("${order.security.strict:false}")
    private boolean strict;

    @Value("${order.jwt.secret:}")
    private String jwtSecret;

    @Value("${integration.trace.enabled:true}")
    private boolean traceEnabled;

    @Value("${integration.trace.access-secret:}")
    private String traceAccessSecret;

    @Override
    public void afterPropertiesSet() {
        List<String> problems = new ArrayList<>();

        if (jwtSecret == null || jwtSecret.isBlank()) {
            problems.add("JWT_SECRET 未配置");
        } else if (jwtSecret.length() < MIN_SECRET_LENGTH) {
            problems.add("JWT_SECRET 长度不足 " + MIN_SECRET_LENGTH + " 字节");
        } else if (DEMO_SECRETS.contains(jwtSecret)) {
            problems.add("JWT_SECRET 仍是仓库内置示例值");
        }

        if (traceEnabled) {
            if (traceAccessSecret == null || traceAccessSecret.isBlank()) {
                problems.add("TRACE_ACCESS_SECRET 未配置，将无法调用溯源平台内部接口");
            } else if (DEMO_SECRETS.contains(traceAccessSecret)) {
                problems.add("TRACE_ACCESS_SECRET 仍是仓库内置示例值");
            }
        }

        if (problems.isEmpty()) {
            return;
        }
        String message = "安全配置检查未通过：" + String.join("；", problems);
        if (strict) {
            throw new IllegalStateException(message
                    + "。严格模式（SECURITY_STRICT=true）下拒绝启动，请通过环境变量注入随机密钥。");
        }
        log.warn("{}。当前为宽松模式（order.security.strict=false），仅可用于本地开发。", message);
    }
}
