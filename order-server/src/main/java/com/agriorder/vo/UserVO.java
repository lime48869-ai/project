package com.agriorder.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserVO {

    private Long id;
    private String username;
    private String realName;
    /** 平台昵称（评价展示用） */
    private String nickname;
    private String role;
    private String roleName;
    private String phone;
    private String orgName;
    private String avatar;
    private Integer status;
    private LocalDateTime createdAt;
}
