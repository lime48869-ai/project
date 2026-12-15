package com.agriorder.common;

import lombok.Getter;

/**
 * 配送方式：备货时由商户确定。
 * <pre>
 * PLATFORM 平台配送 —— 生成骑手任务，进入配送任务池，商户看不到收货人隐私信息
 * MERCHANT 商家自配送 —— 不生成骑手任务，商户自己送货，可见完整收货信息
 * </pre>
 */
@Getter
public enum DeliveryMode {

    PLATFORM("PLATFORM", "平台配送"),
    MERCHANT("MERCHANT", "商家自配送");

    private final String code;
    private final String label;

    DeliveryMode(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** 空值按平台配送处理（默认值） */
    public static DeliveryMode of(String code) {
        if (code == null || code.isBlank()) {
            return PLATFORM;
        }
        for (DeliveryMode m : values()) {
            if (m.code.equalsIgnoreCase(code)) {
                return m;
            }
        }
        throw new IllegalArgumentException("未知配送方式：" + code);
    }

    public static String labelOf(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        for (DeliveryMode m : values()) {
            if (m.code.equalsIgnoreCase(code)) {
                return m.label;
            }
        }
        return code;
    }

    public static boolean isMerchant(String code) {
        return of(code) == MERCHANT;
    }
}
