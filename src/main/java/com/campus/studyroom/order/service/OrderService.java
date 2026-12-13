package com.campus.studyroom.order.service;

import com.campus.studyroom.order.dto.OrderVO;
import com.campus.studyroom.order.dto.PayDTO;

public interface OrderService {

    OrderVO createOrder(Long reservationId);

    OrderVO pay(PayDTO dto);

    void refund(Long orderId, String reason);

    OrderVO getByOrderNo(String orderNo);
}
