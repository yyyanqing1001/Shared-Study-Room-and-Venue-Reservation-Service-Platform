package com.campus.studyroom.order.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.order.dto.OrderVO;
import com.campus.studyroom.order.dto.PayDTO;
import com.campus.studyroom.order.service.OrderService;
import org.springframework.stereotype.Service;

/**
 * TODO: 订单创建、支付状态流转、退款记录与超时关单逻辑。
 */
@Service
public class OrderServiceImpl implements OrderService {

    @Override
    public OrderVO createOrder(Long reservationId) {
        throw new BizException("创建订单逻辑待实现");
    }

    @Override
    public OrderVO pay(PayDTO dto) {
        throw new BizException("支付逻辑待实现");
    }

    @Override
    public void refund(Long orderId, String reason) {
        throw new BizException("退款逻辑待实现");
    }

    @Override
    public OrderVO getByOrderNo(String orderNo) {
        throw new BizException("查询订单逻辑待实现");
    }
}
