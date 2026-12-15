package com.agriorder.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("订单状态机流转规则单元测试")
class OrderStatusTest {

    @Test
    @DisplayName("正常履约主链路与合法异常分支均允许")
    void legalTransitionsAllowed() {
        assertTrue(OrderStatus.CREATED.canTransitionTo(OrderStatus.PAID));
        assertTrue(OrderStatus.CREATED.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.PAID.canTransitionTo(OrderStatus.STOCKED));
        assertTrue(OrderStatus.PAID.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.STOCKED.canTransitionTo(OrderStatus.DELIVERING));
        assertTrue(OrderStatus.STOCKED.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.DELIVERING.canTransitionTo(OrderStatus.SIGNED));
        assertTrue(OrderStatus.DELIVERING.canTransitionTo(OrderStatus.REJECTED));
        assertTrue(OrderStatus.REJECTED.canTransitionTo(OrderStatus.REFUNDED));
    }

    @Test
    @DisplayName("跳级流转、回退与终态二次变更加以拒绝")
    void illegalTransitionsRejected() {
        assertFalse(OrderStatus.CREATED.canTransitionTo(OrderStatus.DELIVERING));
        assertFalse(OrderStatus.PAID.canTransitionTo(OrderStatus.PAID));
        assertFalse(OrderStatus.SIGNED.canTransitionTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.SIGNED.canTransitionTo(OrderStatus.REFUNDED));
        assertFalse(OrderStatus.CANCELLED.canTransitionTo(OrderStatus.PAID));
        assertFalse(OrderStatus.REFUNDED.canTransitionTo(OrderStatus.SIGNED));
    }
}
