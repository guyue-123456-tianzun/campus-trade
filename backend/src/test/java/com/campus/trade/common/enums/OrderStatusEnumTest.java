package com.campus.trade.common.enums;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusEnumTest {

    private static final int[] ALL = {10, 20, 30, 40, 60, 70, 80, 90};

    @Test
    void legalTransitionsShouldBeAllowed() {
        int[][] legal = {
                {10, 20}, {10, 90},
                {20, 30}, {20, 60},
                {30, 40}, {30, 60},
                {60, 80}, {60, 70},
                {70, 80}, {70, 20}, {70, 30}
        };
        for (int[] pair : legal) {
            assertTrue(OrderStatusEnum.canTransitTo(pair[0], pair[1]), "should allow " + pair[0] + "->" + pair[1]);
        }
    }

    @Test
    void illegalTransitionsShouldBeRejected() {
        int illegalCount = 0;
        for (int from : ALL) {
            for (int to : ALL) {
                boolean legal = (from == 10 && (to == 20 || to == 90))
                        || (from == 20 && (to == 30 || to == 60))
                        || (from == 30 && (to == 40 || to == 60))
                        || (from == 60 && (to == 80 || to == 70))
                        || (from == 70 && (to == 80 || to == 20 || to == 30));
                boolean allowed = OrderStatusEnum.canTransitTo(from, to);
                assertEquals(legal, allowed, from + "->" + to);
                if (!legal) {
                    illegalCount++;
                }
            }
        }
        assertEquals(64 - 11, illegalCount);
    }

    @Test
    void terminalStatesShouldHaveNoOutgoingTransition() {
        for (int terminal : new int[]{40, 80, 90}) {
            for (int to : ALL) {
                assertFalse(OrderStatusEnum.canTransitTo(terminal, to), terminal + "->" + to);
            }
        }
    }

    @Test
    void allowedActionsShouldFollowRoleAndStatus() {
        assertEquals(List.of("PAY", "CANCEL"), OrderStatusEnum.allowedActions(10, true, false));
        assertEquals(List.of(), OrderStatusEnum.allowedActions(10, false, false));

        assertEquals(List.of("REQUEST_REFUND", "CONTACT_SELLER"), OrderStatusEnum.allowedActions(20, true, false));
        assertEquals(List.of("GENERATE_PICKUP_CODE"), OrderStatusEnum.allowedActions(20, false, false));

        assertEquals(List.of("CONFIRM", "REQUEST_REFUND"), OrderStatusEnum.allowedActions(30, true, false));
        assertEquals(List.of(), OrderStatusEnum.allowedActions(30, false, false));

        assertEquals(List.of("REVIEW", "VIEW_DETAIL"), OrderStatusEnum.allowedActions(40, true, false));
        assertEquals(List.of("VIEW_DETAIL"), OrderStatusEnum.allowedActions(40, true, true));

        assertEquals(List.of(), OrderStatusEnum.allowedActions(60, true, false));
        assertEquals(List.of("AGREE_REFUND", "REJECT_REFUND"), OrderStatusEnum.allowedActions(60, false, false));

        assertEquals(List.of(), OrderStatusEnum.allowedActions(70, true, false));
        assertEquals(List.of(), OrderStatusEnum.allowedActions(70, false, false));
        assertEquals(List.of("VIEW_DETAIL"), OrderStatusEnum.allowedActions(80, true, false));
        assertEquals(List.of("VIEW_DETAIL"), OrderStatusEnum.allowedActions(90, false, false));
    }

    @Test
    void textOfShouldMapCodes() {
        assertEquals("待付款", OrderStatusEnum.textOf(10));
        assertEquals("待交付", OrderStatusEnum.textOf(20));
        assertEquals("待确认", OrderStatusEnum.textOf(30));
        assertEquals("已完成", OrderStatusEnum.textOf(40));
        assertEquals("退款中", OrderStatusEnum.textOf(60));
        assertEquals("仲裁中", OrderStatusEnum.textOf(70));
        assertEquals("已退款", OrderStatusEnum.textOf(80));
        assertEquals("已取消", OrderStatusEnum.textOf(90));
    }
}
