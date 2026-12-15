package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.PageResult;
import com.agriorder.common.Result;
import com.agriorder.dto.InboundDTO;
import com.agriorder.service.BatchService;
import com.agriorder.vo.BatchVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "05-溯源批次", description = "按溯源码入库、批次余量管理")
@RestController
@RequestMapping("/api/product-batches")
@RequiredArgsConstructor
public class ProductBatchController {

    private final BatchService batchService;

    @Operation(summary = "按溯源码入库（商户/管理员）")
    @PostMapping
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<Long> inbound(@Valid @RequestBody InboundDTO dto) {
        return Result.ok("入库成功", batchService.inbound(dto));
    }

    @Operation(summary = "批次分页（商户/管理员）")
    @GetMapping
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<PageResult<BatchVO>> page(@RequestParam(defaultValue = "1") int pageNum,
                                            @RequestParam(defaultValue = "10") int pageSize,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Long productId,
                                            @RequestParam(required = false) String status) {
        return Result.ok(batchService.page(pageNum, pageSize, keyword, productId, status));
    }

    @Operation(summary = "批次上下架（商户/管理员）")
    @PutMapping("/{id}/status")
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        batchService.updateStatus(id, status);
        return Result.ok("批次状态已更新", null);
    }

    @Operation(summary = "召回对账：把溯源已召回的批次在本系统冻结（管理员）")
    @PostMapping("/recall-sync")
    @RequireRole("ADMIN")
    public Result<Integer> syncRecalled(@RequestParam(defaultValue = "200") int limit) {
        int frozen = batchService.syncRecalledBatches(limit);
        return Result.ok("已完成召回对账，冻结 " + frozen + " 个批次", frozen);
    }

    @Operation(summary = "商品可售批次（登录可见）")
    @GetMapping("/product/{productId}")
    public Result<List<BatchVO>> available(@PathVariable Long productId) {
        return Result.ok(batchService.availableByProduct(productId));
    }
}
