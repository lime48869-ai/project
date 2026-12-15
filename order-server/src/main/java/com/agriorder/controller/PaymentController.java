package com.agriorder.controller;

import com.agriorder.common.PageQuery;
import com.agriorder.common.PageResult;
import com.agriorder.common.Result;
import com.agriorder.service.PaymentService;
import com.agriorder.vo.PaymentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "10-支付流水", description = "支付与退款流水查询")
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "流水分页（按角色数据范围）")
    @GetMapping
    public Result<PageResult<PaymentVO>> page(PageQuery query,
                                              @RequestParam(required = false) Long orderId,
                                              @RequestParam(required = false) String type) {
        return Result.ok(paymentService.page(query, orderId, type));
    }

    @Operation(summary = "订单流水")
    @GetMapping("/order/{orderId}")
    public Result<List<PaymentVO>> byOrder(@PathVariable Long orderId) {
        return Result.ok(paymentService.byOrder(orderId));
    }
}
