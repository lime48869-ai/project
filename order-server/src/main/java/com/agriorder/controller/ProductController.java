package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.PageResult;
import com.agriorder.common.Result;
import com.agriorder.dto.ProductDTO;
import com.agriorder.dto.ProductQuery;
import com.agriorder.service.ProductService;
import com.agriorder.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "04-商品管理", description = "商品分页、详情、上下架、库存")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "商品分页（学生看全部，商户看自己）")
    @GetMapping
    public Result<PageResult<ProductVO>> page(ProductQuery query) {
        return Result.ok(productService.page(query));
    }

    @Operation(summary = "商品详情")
    @GetMapping("/{id}")
    public Result<ProductVO> detail(@PathVariable Long id) {
        return Result.ok(productService.detail(id));
    }

    @Operation(summary = "新建商品（商户/管理员）")
    @PostMapping
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<Long> create(@Valid @RequestBody ProductDTO dto) {
        return Result.ok("商品创建成功", productService.create(dto));
    }

    @Operation(summary = "修改商品（商户/管理员）")
    @PutMapping("/{id}")
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ProductDTO dto) {
        productService.update(id, dto);
        return Result.ok("商品已更新", null);
    }

    @Operation(summary = "删除商品（商户/管理员）")
    @DeleteMapping("/{id}")
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return Result.ok("商品已删除", null);
    }

    @Operation(summary = "上架/下架")
    @PutMapping("/{id}/status")
    @RequireRole({"MERCHANT", "ADMIN"})
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        productService.updateStatus(id, status);
        return Result.ok("状态已更新", null);
    }
}
