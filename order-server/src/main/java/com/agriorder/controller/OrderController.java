package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.PageResult;
import com.agriorder.common.Result;
import com.agriorder.dto.OrderCreateDTO;
import com.agriorder.dto.OrderQuery;
import com.agriorder.dto.RejectDTO;
import com.agriorder.service.OrderService;
import com.agriorder.vo.OrderDetailVO;
import com.agriorder.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "08-订单", description = "下单、支付、备货、签收、取消、拒收")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "下单（按商户自动拆单）")
    @PostMapping
    @RequireRole("STUDENT")
    public Result<List<OrderVO>> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.ok("下单成功", orderService.create(dto));
    }

    @Operation(summary = "订单分页（按角色数据范围）")
    @GetMapping
    public Result<PageResult<OrderVO>> page(OrderQuery query) {
        return Result.ok(orderService.page(query));
    }

    @Operation(summary = "订单详情（含明细、状态日志、支付、配送）")
    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id));
    }

    @Operation(summary = "模拟支付")
    @PostMapping("/{id}/pay")
    @RequireRole("STUDENT")
    public Result<Void> pay(@PathVariable Long id) {
        orderService.pay(id);
        return Result.ok("支付成功", null);
    }

    @Operation(summary = "取消订单（学生取消未支付 / 商户缺货取消）")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String reason) {
        orderService.cancel(id, reason);
        return Result.ok("订单已取消", null);
    }

    @Operation(summary = "商户备货（可选平台配送/商家自配送）")
    @PostMapping("/{id}/stock")
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<Void> stock(@PathVariable Long id,
                              @RequestParam(required = false) String deliveryMode) {
        orderService.stock(id, deliveryMode);
        return Result.ok("备货完成", null);
    }

    @Operation(summary = "商家自配送发车（不经过骑手）")
    @PostMapping("/{id}/deliver")
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<Void> deliver(@PathVariable Long id) {
        orderService.deliver(id);
        return Result.ok("已开始配送", null);
    }

    @Operation(summary = "签收")
    @PostMapping("/{id}/sign")
    @RequireRole({"STUDENT", "RIDER", "MERCHANT", "ADMIN"})
    public Result<Void> sign(@PathVariable Long id) {
        orderService.sign(id);
        return Result.ok("已签收", null);
    }

    @Operation(summary = "拒收（自动退款）")
    @PostMapping("/{id}/reject")
    @RequireRole({"STUDENT", "RIDER", "ADMIN"})
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody RejectDTO dto) {
        orderService.reject(id, dto.getReason());
        return Result.ok("已拒收并退款", null);
    }
}
