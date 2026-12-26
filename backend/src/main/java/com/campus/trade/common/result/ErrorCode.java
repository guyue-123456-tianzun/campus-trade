package com.campus.trade.common.result;

import lombok.Getter;

/**
 * 错误码分段（与 spec-campus-trade.md §11.4 保持一致；新增错误码必须先更新规范）。
 * 段：0 成功｜1xxxx 通用/参数｜2xxxx 用户/认证｜3xxxx 商品｜4xxxx 订单/资金｜5xxxx 内容安全｜6xxxx 即时通讯｜9xxxx 系统
 */
@Getter
public enum ErrorCode {

    SUCCESS(0, "ok", 200),

    // ===== 10000–10999 通用 / 参数 =====
    PARAM_INVALID(10001, "参数校验失败", 400),
    UNAUTHORIZED(10002, "未登录或登录已过期", 401),
    FORBIDDEN(10003, "无权限", 403),
    NOT_FOUND(10004, "资源不存在", 404),
    TOO_MANY_REQUESTS(10005, "请求过于频繁，请稍后重试", 429),

    // ===== 20000–20999 用户 / 认证 =====
    STUDENT_NO_EXISTS(20001, "学号已注册", 409),
    LOGIN_FAILED(20002, "学号或密码错误", 400),
    ACCOUNT_DISABLED(20003, "账号被禁用", 403),
    NOT_CERTIFIED(20004, "未通过校园认证", 403),
    VERIFY_CODE_INVALID(20005, "验证码错误或过期", 400),

    // ===== 30000–30999 商品 =====
    ITEM_NOT_FOUND(30001, "商品不存在", 404),
    ITEM_OFF_SHELF(30002, "商品已下架或已售出", 400),
    ITEM_LOCKED(30003, "该商品已被他人下单", 409),
    CANNOT_BUY_OWN_ITEM(30004, "不能购买自己的商品", 400),
    ITEM_CONTENT_VIOLATION(30005, "商品含违规内容", 400),
    IMAGE_LIMIT_EXCEEDED(30006, "图片数量超限", 400),
    ITEM_CANNOT_RELIST(30007, "该状态下不可上架", 400),

    // ===== 40000–40999 订单 / 资金 =====
    ORDER_NOT_FOUND(40001, "订单不存在", 404),
    ORDER_STATUS_INVALID(40002, "订单状态不允许此操作", 400),
    INSUFFICIENT_BALANCE(40003, "余额不足", 400),
    PICKUP_CODE_WRONG(40004, "取货码错误", 400),
    PICKUP_CODE_LOCKED(40005, "取货码错误次数过多，请 10 分钟后再试", 429),
    REFUND_ALREADY_EXISTS(40006, "退款申请已存在", 409),
    ORDER_FORBIDDEN(40007, "无权操作该订单", 403),
    TOO_MANY_PENDING_ORDERS(40008, "待付款订单过多，请先支付或取消", 400),

    // ===== 50000–50999 内容安全 =====
    SENSITIVE_WORD(50001, "内容包含敏感词", 400),
    REPORTED_PENDING_AUDIT(50002, "该内容已被举报待审核", 400),
    PUBLISH_RATE_LIMITED(50003, "发布频率超限", 429),

    // ===== 60000–60999 即时通讯 =====
    SESSION_NOT_FOUND(60001, "会话不存在", 404),
    CHAT_TOO_FAST(60002, "消息发送过快", 429),
    MESSAGE_TOO_LONG(60004, "消息过长", 400),
    WS_UNAUTHORIZED(60005, "WebSocket 连接未认证", 401),

    // ===== 90000–90999 系统 =====
    SYSTEM_BUSY(90001, "系统繁忙，请稍后重试", 500),
    UPLOAD_FAILED(90002, "文件上传失败", 400),
    THIRD_PARTY_ERROR(90003, "第三方服务异常", 502);

    private final int code;
    private final String message;
    private final int httpStatus;

    ErrorCode(int code, String message, int httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public static ErrorCode fromCode(int code) {
        for (ErrorCode value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        return null;
    }
}
