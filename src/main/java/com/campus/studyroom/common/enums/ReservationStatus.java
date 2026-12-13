package com.campus.studyroom.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 预约状态（全员共用）
 */
@Getter
@AllArgsConstructor
public enum ReservationStatus {

    PENDING_PAY("待支付"),
    PAID("已支付"),
    CHECKED_IN("已签到"),
    COMPLETED("已完成"),
    CANCELLED("已取消"),
    EXPIRED("已过期");

    private final String description;
}
