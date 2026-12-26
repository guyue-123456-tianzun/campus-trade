package com.campus.trade.common.enums;

import lombok.Getter;

/**
 * 退款/仲裁单状态（refund.status）：0 待处理 / 1 已同意 / 2 已拒绝 / 3 仲裁退款 / 4 仲裁驳回。
 */
@Getter
public enum RefundStatusEnum {

    PENDING(0, "待处理"),
    AGREED(1, "已同意"),
    REJECTED(2, "已拒绝"),
    ARBITRATE_REFUND(3, "仲裁退款"),
    ARBITRATE_REJECT(4, "仲裁驳回");

    private final int code;
    private final String text;

    RefundStatusEnum(int code, String text) {
        this.code = code;
        this.text = text;
    }

    public static String textOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (RefundStatusEnum value : values()) {
            if (value.code == code) {
                return value.text;
            }
        }
        return "未知";
    }
}
