package com.campus.trade.common.exception;

import com.campus.trade.common.result.ErrorCode;
import lombok.Getter;

/**
 * 业务异常：message 面向用户，可安全返回前端；系统异常由 GlobalExceptionHandler 统一吞掉细节。
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }
}
