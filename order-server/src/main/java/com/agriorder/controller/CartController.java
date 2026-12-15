package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.Result;
import com.agriorder.dto.CartDTO;
import com.agriorder.service.CartService;
import com.agriorder.vo.CartVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "06-购物车", description = "加购、改量、勾选、删除")
@RestController
@RequestMapping("/api/cart")
@RequireRole("STUDENT")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @Operation(summary = "购物车列表")
    @GetMapping
    public Result<List<CartVO>> list() {
        return Result.ok(cartService.list());
    }

    @Operation(summary = "加入购物车")
    @PostMapping
    public Result<Long> add(@Valid @RequestBody CartDTO dto) {
        return Result.ok("已加入购物车", cartService.add(dto));
    }

    @Operation(summary = "修改数量")
    @PutMapping("/{id}/quantity")
    public Result<Void> updateQuantity(@PathVariable Long id, @RequestParam Integer quantity) {
        cartService.updateQuantity(id, quantity);
        return Result.ok();
    }

    @Operation(summary = "勾选/取消勾选")
    @PutMapping("/{id}/selected")
    public Result<Void> updateSelected(@PathVariable Long id, @RequestParam Integer selected) {
        cartService.updateSelected(id, selected);
        return Result.ok();
    }

    @Operation(summary = "全选/全不选")
    @PutMapping("/selected")
    public Result<Void> selectAll(@RequestParam Integer selected) {
        cartService.selectAll(selected);
        return Result.ok();
    }

    @Operation(summary = "删除条目")
    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        cartService.remove(id);
        return Result.ok();
    }

    @Operation(summary = "清空已勾选")
    @DeleteMapping("/selected")
    public Result<Void> clearSelected() {
        cartService.clearSelected();
        return Result.ok();
    }
}
