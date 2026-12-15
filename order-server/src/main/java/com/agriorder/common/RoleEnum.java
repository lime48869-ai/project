package com.agriorder.common;

import java.util.Arrays;

/**
 * 角色枚举与中文名
 */
public enum RoleEnum {

    ADMIN("平台管理员"),
    MERCHANT("商户"),
    RIDER("配送员"),
    STUDENT("学生");

    private final String label;

    RoleEnum(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static String labelOf(String code) {
        return Arrays.stream(values())
                .filter(r -> r.name().equalsIgnoreCase(code))
                .map(RoleEnum::getLabel)
                .findFirst()
                .orElse(code);
    }
}
