package com.agriorder.controller;

import com.agriorder.common.Result;
import com.agriorder.entity.Notification;
import com.agriorder.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "12-站内通知", description = "通知列表、已读")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "我的通知")
    @GetMapping
    public Result<List<Notification>> list() {
        return Result.ok(notificationService.list());
    }

    @Operation(summary = "未读数量")
    @GetMapping("/unread-count")
    public Result<Long> unread() {
        return Result.ok(notificationService.unreadCount());
    }

    @Operation(summary = "标记已读")
    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        notificationService.markRead(id);
        return Result.ok();
    }

    @Operation(summary = "全部已读")
    @PutMapping("/read-all")
    public Result<Void> markAllRead() {
        notificationService.markAllRead();
        return Result.ok("已全部标记为已读", null);
    }
}
