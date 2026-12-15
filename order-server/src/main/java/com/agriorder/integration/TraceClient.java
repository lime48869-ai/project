package com.agriorder.integration;

import com.agriorder.integration.dto.TraceApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * 溯源平台 HTTP 客户端：RestClient + 连接/读取超时
 */
@Slf4j
@Component
public class TraceClient {

    private final TraceProperties properties;
    private final RestClient restClient;

    public TraceClient(TraceProperties properties) {
        this.properties = properties;
        ClientHttpRequestFactory factory = ClientHttpRequestFactories.get(
                ClientHttpRequestFactorySettings.DEFAULTS
                        .withConnectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                        .withReadTimeout(Duration.ofMillis(properties.getReadTimeoutMs())));
        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .defaultHeader("Accept", "application/json")
                .build();
    }

    /**
     * 调用溯源平台查询接口。
     * <p>携带内部服务密钥：完整履历只对购买者开放，服务端之间的调用属于受信通道，
     * 用户侧是否可查由 {@code SourceController} 校验订单归属决定。
     */
    public TraceApiResponse query(String traceCode) {
        return restClient.get()
                .uri("/api/trace/query/{code}", traceCode)
                .header("X-Forwarded-For", "agri-order")
                .header("X-Trace-Service", properties.getAccessSecret())
                .retrieve()
                .body(TraceApiResponse.class);
    }
}
