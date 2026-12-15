package com.agriorder.service.impl;

import com.agriorder.common.UserContext;
import com.agriorder.entity.Notification;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.NotificationMapper;
import com.agriorder.service.NotificationService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper notificationMapper;

    @Override
    public List<Notification> list() {
        return notificationMapper.selectList(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, UserContext.getUserId())
                .orderByDesc(Notification::getCreatedAt)
                .last("LIMIT 100"));
    }

    @Override
    public long unreadCount() {
        return notificationMapper.selectCount(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, UserContext.getUserId())
                .eq(Notification::getIsRead, 0));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long id) {
        Notification n = notificationMapper.selectById(id);
        if (n == null) {
            throw BusinessException.notFound("通知不存在");
        }
        if (!n.getUserId().equals(UserContext.getUserId())) {
            throw BusinessException.forbidden("无权操作他人通知");
        }
        Notification update = new Notification();
        update.setId(id);
        update.setIsRead(1);
        notificationMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAllRead() {
        notificationMapper.update(null, Wrappers.<Notification>lambdaUpdate()
                .set(Notification::getIsRead, 1)
                .eq(Notification::getUserId, UserContext.getUserId())
                .eq(Notification::getIsRead, 0));
    }

    @Override
    public void notify(Long userId, String title, String content, String bizType, Long bizId) {
        try {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setTitle(title);
            n.setContent(content);
            n.setBizType(bizType);
            n.setBizId(bizId);
            n.setIsRead(0);
            notificationMapper.insert(n);
        } catch (Exception e) {
            // 通知失败不影响主流程
            log.warn("发送站内通知失败: {}", e.getMessage());
        }
    }
}
