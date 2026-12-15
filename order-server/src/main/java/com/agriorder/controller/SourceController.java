package com.agriorder.controller;

import com.agriorder.common.Result;
import com.agriorder.exception.BusinessException;
import com.agriorder.integration.TraceService;
import com.agriorder.mapper.ProductBatchMapper;
import com.agriorder.service.OrderService;
import com.agriorder.vo.OrderDetailVO;
import com.agriorder.vo.OrderItemVO;
import com.agriorder.vo.SourceVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "13-溯源对接", description = "代理溯源平台，返回来源履历、下单前摘要与跨站核验票据")
@RestController
@RequestMapping("/api/source")
@RequiredArgsConstructor
public class SourceController {

    private final TraceService traceService;
    private final OrderService orderService;
    private final ProductBatchMapper batchMapper;

    @Operation(summary = "按溯源码查询完整来源（限本人订单或本商户批次中的溯源码）")
    @GetMapping("/trace/{code}")
    public Result<SourceVO> trace(@PathVariable String code) {
        if (!orderService.ownsTraceCode(code)) {
            throw BusinessException.forbidden("该溯源码不在您的有效订单或商品批次中，请下单支付后查看完整履历");
        }
        return Result.ok(traceService.query(code));
    }

    @Operation(summary = "下单前在售批次产地与质检摘要（脱敏溯源码与操作人，符合涂层保护机制）")
    @GetMapping("/preview/{code}")
    public Result<SourceVO> preview(@PathVariable String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase();
        if (batchMapper.countActiveByTraceCode(normalized) == 0 && !orderService.ownsTraceCode(normalized)) {
            throw BusinessException.notFound("未找到对应的在售批次");
        }
        return Result.ok(traceService.queryPreview(normalized));
    }

    @Operation(summary = "签发溯源平台短期跨站核验票据（5 分钟有效）")
    @GetMapping("/ticket/{code}")
    public Result<Map<String, Object>> ticket(@PathVariable String code) {
        if (!orderService.ownsTraceCode(code)) {
            throw BusinessException.forbidden("该溯源码不在您的有效订单或商品批次中，无法签发跨站凭证");
        }
        return Result.ok(traceService.issueJumpTicket(code));
    }

    @Operation(summary = "订单商品的溯源信息聚合")
    @GetMapping("/order/{orderId}")
    public Result<List<Map<String, Object>>> orderSource(@PathVariable Long orderId) {
        OrderDetailVO order = orderService.detail(orderId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (OrderItemVO item : order.getItems()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("productId", item.getProductId());
            row.put("productName", item.getProductName());
            row.put("traceCode", item.getTraceCode());
            row.put("source", item.getTraceCode() == null ? null : traceService.query(item.getTraceCode()));
            result.add(row);
        }
        return Result.ok(result);
    }
}
