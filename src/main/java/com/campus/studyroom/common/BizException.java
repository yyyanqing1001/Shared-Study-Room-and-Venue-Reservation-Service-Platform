package com.campus.studyroom.common;

import lombok.Getter;

/**
 * 自定义业务异常（A同学负责）
 */
@Getter
public class BizException extends RuntimeException {

    private final Integer code;

    public BizException(String message) {
        this(ResultCode.INTERNAL_ERROR.getCode(), message);
    }

    public BizException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public BizException(ResultCode resultCode) {
        this(resultCode.getCode(), resultCode.getMessage());
    }
}
