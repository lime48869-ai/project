package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.PageResult;
import com.agriorder.common.Result;
import com.agriorder.dto.UserDTO;
import com.agriorder.dto.UserQuery;
import com.agriorder.service.UserService;
import com.agriorder.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "02-用户管理", description = "用户分页、启停、资料维护")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "用户分页（管理员）")
    @GetMapping
    @RequireRole("ADMIN")
    public Result<PageResult<UserVO>> page(UserQuery query) {
        return Result.ok(userService.page(query));
    }

    @Operation(summary = "用户详情（管理员）")
    @GetMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.ok(userService.detail(id));
    }

    @Operation(summary = "新增用户（管理员）")
    @PostMapping
    @RequireRole("ADMIN")
    public Result<Long> create(@Valid @RequestBody UserDTO dto,
                               @RequestParam String username,
                               @RequestParam(defaultValue = "123456") String password) {
        return Result.ok("用户创建成功", userService.create(dto, username, password));
    }

    @Operation(summary = "修改用户（管理员）")
    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UserDTO dto) {
        userService.update(id, dto);
        return Result.ok("用户已更新", null);
    }

    @Operation(summary = "启用/禁用（管理员）")
    @PutMapping("/{id}/status")
    @RequireRole("ADMIN")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        return Result.ok("状态已更新", null);
    }

    @Operation(summary = "修改个人资料")
    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody UserDTO dto) {
        userService.updateProfile(dto);
        return Result.ok("资料已更新", null);
    }
}
