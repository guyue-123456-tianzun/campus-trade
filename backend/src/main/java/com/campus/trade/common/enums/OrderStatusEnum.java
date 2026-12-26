package com.campus.trade.common.enums;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 订单状态（orders.status）与状态机行为（spec §7）。
 * 详细流转、前置条件与副作用以 spec §7.2 状态转换表为准。
 */
@Getter
public enum OrderStatusEnum {

    PENDING_PAY(10, "待付款"),
    PAID(20, "待交付"),
    DELIVERED(30, "待确认"),
    FINISHED(40, "已完成"),
    REFUNDING(60, "退款中"),
    ARBITRATING(70, "仲裁中"),
    REFUNDED(80, "已退款"),
    CANCELLED(90, "已取消");

    private final int code;
    private final String text;

    OrderStatusEnum(int code, String text) {
        this.code = code;
        this.text = text;
    }

    public static String textOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (OrderStatusEnum value : values()) {
            if (value.code == code) {
                return value.text;
            }
        }
        return "未知";
    }

    /** 合法状态转换对（from -> to），用于状态机单测与防御性校验 */
    private static final Set<String> ALLOWED_TRANSITIONS = Set.of(
            "10->20", "10->90",
            "20->30", "20->60",
            "30->40", "30->60",
            "60->80", "60->70",
            "70->80", "70->20", "70->30"
    );

    public static boolean canTransitTo(int from, int to) {
        return ALLOWED_TRANSITIONS.contains(from + "->" + to);
    }

    /**
     * 前端按钮可见性的唯一依据（spec §7.5）：由后端按「状态 × 角色 × 是否已评价」计算。
     */
    public static List<String> allowedActions(Integer status, boolean isBuyer, boolean reviewed) {
        List<String> actions = new ArrayList<>();
        if (status == null) {
            return actions;
        }
        switch (status) {
            case 10 -> {
                if (isBuyer) {
                    actions.add("PAY");
                    actions.add("CANCEL");
                }
            }
            case 20 -> {
                if (isBuyer) {
                    actions.add("REQUEST_REFUND");
                    actions.add("CONTACT_SELLER");
                } else {
                    actions.add("GENERATE_PICKUP_CODE");
                }
            }
            case 30 -> {
                if (isBuyer) {
                    actions.add("CONFIRM");
                    actions.add("REQUEST_REFUND");
                }
            }
            case 40 -> {
                if (!reviewed) {
                    actions.add("REVIEW");
                }
                actions.add("VIEW_DETAIL");
            }
            case 60 -> {
                if (!isBuyer) {
                    actions.add("AGREE_REFUND");
                    actions.add("REJECT_REFUND");
                }
            }
            case 80, 90 -> actions.add("VIEW_DETAIL");
            default -> {
                // 70 仲裁中：参与方无操作
            }
        }
        return actions;
    }
}
