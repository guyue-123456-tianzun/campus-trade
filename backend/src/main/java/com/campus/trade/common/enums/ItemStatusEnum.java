package com.campus.trade.common.enums;

import lombok.Getter;

/**
 * 商品状态（item.status）：0 待审核 / 1 在售 / 2 已锁定 / 3 已售出 / 4 已下架 / 5 审核驳回 / 6 已删除（逻辑）。
 */
@Getter
public enum ItemStatusEnum {

    PENDING_AUDIT(0, "待审核"),
    ON_SALE(1, "在售"),
    LOCKED(2, "已锁定"),
    SOLD(3, "已售出"),
    OFF_SHELF(4, "已下架"),
    REJECTED(5, "审核驳回"),
    DELETED(6, "已删除");

    private final int code;
    private final String text;

    ItemStatusEnum(int code, String text) {
        this.code = code;
        this.text = text;
    }

    public static String textOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (ItemStatusEnum value : values()) {
            if (value.code == code) {
                return value.text;
            }
        }
        return "未知";
    }
}
