package com.agriorder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserDTO {

    private Long id;

    @NotBlank(message = "姓名不能为空")
    private String realName;

    /** 平台昵称，评价时对外展示；留空则用真实姓名 */
    @Size(max = 50, message = "昵称最多 50 个字符")
    private String nickname;

    @Pattern(regexp = "^(ADMIN|MERCHANT|RIDER|STUDENT)$", message = "角色不合法")
    private String role;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    private String orgName;
    private String avatar;
    private Integer status;
}
