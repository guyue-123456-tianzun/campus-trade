package com.campus.trade.common.enums;

import lombok.Getter;

/**
 * 资金流水类型（与 wallet_flow.type 对应）。
 */
@Getter
public enum FlowTypeEnum {

    RECHARGE(1, "充值"),
    PAY(2, "支付冻结"),
    SETTLE(3, "结算收入"),
    REFUND(4, "退款"),
    FEE(5, "平台手续费");

    private final int code;
    private final String text;

    FlowTypeEnum(int code, String text) {
        this.code = code;
        this.text = text;
    }

    public static String textOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (FlowTypeEnum value : values()) {
            if (value.code == code) {
                return value.text;
            }
        }
        return "未知";
    }
}
