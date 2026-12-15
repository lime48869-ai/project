package com.agriorder.common;

import lombok.Getter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 订单状态机。
 * <pre>
 * CREATED ──pay──▶ PAID ──stock──▶ STOCKED ──claim──▶ DELIVERING ──sign──▶ SIGNED
 *    │               │                                    │
 *  cancel          cancel(缺货)                          reject
 *    ▼               ▼                                    ▼
 * CANCELLED       CANCELLED                      REJECTED ──refund──▶ REFUNDED
 * </pre>
 * 未列出的跳转一律拒绝；SIGNED / CANCELLED / REFUNDED 为终态。
 */
@Getter
public enum OrderStatus {

    CREATED("CREATED", "待支付"),
    PAID("PAID", "待备货"),
    STOCKED("STOCKED", "待配送"),
    DELIVERING("DELIVERING", "配送中"),
    SIGNED("SIGNED", "已签收"),
    CANCELLED("CANCELLED", "已取消"),
    REJECTED("REJECTED", "已拒收"),
    REFUNDED("REFUNDED", "已退款");

    private final String code;
    private final String label;

    OrderStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** 合法流转表 */
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            CREATED, EnumSet.of(PAID, CANCELLED),
            PAID, EnumSet.of(STOCKED, CANCELLED),
            // STOCKED → CANCELLED 仅用于商家自配送在发车前发现无法配送
            STOCKED, EnumSet.of(DELIVERING, CANCELLED),
            DELIVERING, EnumSet.of(SIGNED, REJECTED),
            REJECTED, EnumSet.of(REFUNDED),
            SIGNED, EnumSet.noneOf(OrderStatus.class),
            CANCELLED, EnumSet.noneOf(OrderStatus.class),
            REFUNDED, EnumSet.noneOf(OrderStatus.class)
    );

    public static OrderStatus of(String code) {
        return Arrays.stream(values())
                .filter(s -> s.code.equalsIgnoreCase(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知订单状态：" + code));
    }

    public boolean canTransitionTo(OrderStatus target) {
        return TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }

    public boolean isTerminal() {
        return this == SIGNED || this == CANCELLED || this == REFUNDED;
    }

    public static String labelOf(String code) {
        return Arrays.stream(values())
                .filter(s -> s.code.equals(code))
                .map(OrderStatus::getLabel)
                .findFirst()
                .orElse(code);
    }
}
