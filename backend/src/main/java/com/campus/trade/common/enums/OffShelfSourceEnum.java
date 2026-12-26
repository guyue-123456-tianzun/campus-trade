package com.campus.trade.common.enums;

import lombok.Getter;

/**
 * 下架来源（item.off_shelf_source）：1 卖家下架 / 2 管理员强制或举报自动 / 3 交付后退款。
 * 仅 1、3 的来源允许卖家自行重新上架（spec D26）。
 */
@Getter
public enum OffShelfSourceEnum {

    SELLER(1, "卖家下架"),
    PLATFORM(2, "平台强制下架"),
    REFUND(3, "交付后退款");

    private final int code;
    private final String text;

    OffShelfSourceEnum(int code, String text) {
        this.code = code;
        this.text = text;
    }

    public static String textOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (OffShelfSourceEnum value : values()) {
            if (value.code == code) {
                return value.text;
            }
        }
        return "未知";
    }
}
