package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.Result;
import com.agriorder.dto.AddressDTO;
import com.agriorder.entity.UserAddress;
import com.agriorder.service.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "07-收货地址", description = "地址 CRUD 与默认地址")
@RestController
@RequestMapping("/api/addresses")
@RequireRole("STUDENT")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @Operation(summary = "我的地址列表")
    @GetMapping
    public Result<List<UserAddress>> list() {
        return Result.ok(addressService.list());
    }

    @Operation(summary = "新增地址")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody AddressDTO dto) {
        return Result.ok("地址已保存", addressService.create(dto));
    }

    @Operation(summary = "修改地址")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AddressDTO dto) {
        addressService.update(id, dto);
        return Result.ok("地址已更新", null);
    }

    @Operation(summary = "删除地址")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        addressService.delete(id);
        return Result.ok("地址已删除", null);
    }

    @Operation(summary = "设为默认地址")
    @PutMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id) {
        addressService.setDefault(id);
        return Result.ok("已设为默认地址", null);
    }
}
