package com.agriorder.service;

import com.agriorder.entity.Notification;

import java.util.List;

public interface NotificationService {

    List<Notification> list();

    long unreadCount();

    void markRead(Long id);

    void markAllRead();

    /** 业务侧统一发通知入口 */
    void notify(Long userId, String title, String content, String bizType, Long bizId);
}
