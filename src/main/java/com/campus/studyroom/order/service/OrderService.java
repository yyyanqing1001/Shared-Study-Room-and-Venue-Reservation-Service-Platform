package com.campus.studyroom.order.service;

import com.campus.studyroom.order.dto.OrderVO;
import com.campus.studyroom.order.dto.PayDTO;

/**
 * 订单服务接口（B同学负责）。
 * 签名对外冻结：被 OrderController、C 同学 AI 工具（queryOrder）、前端订单页共同依赖。
 * 状态流转：PENDING_PAY → PAID → REFUNDED；PENDING_PAY → CLOSED（超时/取消）。
 * 维护：ljy
 */
public interface OrderService {

    /** 由预约创建订单（预约须为待支付状态，金额取预约快照） */
    OrderVO createOrder(Long reservationId);

    /** 模拟支付（幂等：已支付直接返回，不重复写流水，并同步预约状态为已支付） */
    OrderVO pay(PayDTO dto);

    /** 申请退款（仅已支付订单可退，写退款记录并取消关联预约） */
    void refund(Long orderId, String reason);

    /** 按订单号查询订单详情 */
    OrderVO getByOrderNo(String orderNo);
}
