package com.campus.studyroom.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 全局状态码（A同学负责）
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "没有权限"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "资源冲突"),
    RESERVATION_CONFLICT(4091, "该时段已被预约"),
    PAY_FAILED(5001, "支付失败"),
    INTERNAL_ERROR(500, "服务器内部错误");

    private final Integer code;
    private final String message;
}
