package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.Result;
import com.agriorder.dto.RejectDTO;
import com.agriorder.service.DeliveryService;
import com.agriorder.vo.TaskVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "09-配送任务", description = "任务池、接单、送达、拒收")
@RestController
@RequestMapping("/api/delivery")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;

    @Operation(summary = "任务列表（配送员看任务池+自己的，管理员看全部）")
    @GetMapping("/tasks")
    @RequireRole({"RIDER", "ADMIN"})
    public Result<List<TaskVO>> tasks(@RequestParam(required = false) String status,
                                      @RequestParam(required = false) String keyword) {
        return Result.ok(deliveryService.tasks(status, keyword));
    }

    @Operation(summary = "我的配送任务")
    @GetMapping("/my")
    @RequireRole("RIDER")
    public Result<List<TaskVO>> my() {
        return Result.ok(deliveryService.myTasks());
    }

    @Operation(summary = "按订单查配送任务")
    @GetMapping("/order/{orderId}")
    public Result<TaskVO> byOrder(@PathVariable Long orderId) {
        return Result.ok(deliveryService.byOrder(orderId));
    }

    @Operation(summary = "接单")
    @PostMapping("/tasks/{id}/claim")
    @RequireRole("RIDER")
    public Result<Void> claim(@PathVariable Long id) {
        deliveryService.claim(id);
        return Result.ok("接单成功", null);
    }

    @Operation(summary = "确认送达")
    @PostMapping("/tasks/{id}/complete")
    @RequireRole("RIDER")
    public Result<Void> complete(@PathVariable Long id) {
        deliveryService.complete(id);
        return Result.ok("已送达", null);
    }

    @Operation(summary = "登记拒收")
    @PostMapping("/tasks/{id}/reject")
    @RequireRole("RIDER")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody RejectDTO dto) {
        deliveryService.reject(id, dto.getReason());
        return Result.ok("已登记拒收并退款", null);
    }
}
