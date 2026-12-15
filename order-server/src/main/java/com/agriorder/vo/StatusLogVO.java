package com.agriorder.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StatusLogVO {

    private Long id;
    private String fromStatus;
    private String fromStatusName;
    private String toStatus;
    private String toStatusName;
    private String action;
    private String actionName;
    private String remark;
    private Long operatorId;
    private String operatorName;
    /** 操作人角色，用于非管理员视角下的身份脱敏 */
    private String operatorRole;
    private LocalDateTime createdAt;
}
