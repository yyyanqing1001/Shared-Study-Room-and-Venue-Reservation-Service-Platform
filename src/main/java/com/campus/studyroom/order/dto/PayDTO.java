package com.campus.studyroom.order.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 模拟支付请求对象（B同学负责）。
 * 前端订单详情页「支付」按钮提交，对应 POST /api/orders/pay。
 */
@Data
public class PayDTO {

    /** 订单号，必填 */
    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    /** 支付方式（模拟），缺省为 MOCK */
    private String payMethod;
}
