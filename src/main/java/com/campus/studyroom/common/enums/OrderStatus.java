package com.campus.studyroom.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态（全员共用）
 */
@Getter
@AllArgsConstructor
public enum OrderStatus {

    PENDING_PAY("待支付"),
    PAID("已支付"),
    REFUNDING("退款中"),
    REFUNDED("已退款"),
    CLOSED("已关闭");

    private final String description;
}
