package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.Result;
import com.agriorder.dto.CategoryDTO;
import com.agriorder.entity.ProductCategory;
import com.agriorder.service.CategoryService;
import com.agriorder.vo.CategoryTreeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "03-品类管理", description = "商品品类树")
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "品类树")
    @GetMapping("/tree")
    public Result<List<CategoryTreeVO>> tree() {
        return Result.ok(categoryService.tree());
    }

    @Operation(summary = "品类平铺列表")
    @GetMapping
    public Result<List<ProductCategory>> list() {
        return Result.ok(categoryService.list());
    }

    @Operation(summary = "新增品类（管理员）")
    @PostMapping
    @RequireRole("ADMIN")
    public Result<Long> create(@Valid @RequestBody CategoryDTO dto) {
        return Result.ok("品类已新增", categoryService.create(dto));
    }

    @Operation(summary = "修改品类（管理员）")
    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CategoryDTO dto) {
        dto.setId(id);
        categoryService.update(dto);
        return Result.ok("品类已更新", null);
    }

    @Operation(summary = "删除品类（管理员）")
    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok("品类已删除", null);
    }
}
