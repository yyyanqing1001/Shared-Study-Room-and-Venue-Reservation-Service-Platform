package com.campus.studyroom.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import com.campus.studyroom.common.enums.OrderStatus;
import com.campus.studyroom.common.enums.ReservationStatus;
import com.campus.studyroom.order.dto.OrderVO;
import com.campus.studyroom.order.dto.PayDTO;
import com.campus.studyroom.order.entity.Order;
import com.campus.studyroom.order.entity.PaymentRecord;
import com.campus.studyroom.order.entity.Refund;
import com.campus.studyroom.order.mapper.OrderMapper;
import com.campus.studyroom.order.mapper.PaymentRecordMapper;
import com.campus.studyroom.order.mapper.RefundMapper;
import com.campus.studyroom.order.service.OrderService;
import com.campus.studyroom.reservation.entity.Reservation;
import com.campus.studyroom.reservation.mapper.ReservationMapper;
import com.campus.studyroom.venue.entity.Venue;
import com.campus.studyroom.venue.service.VenueService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 订单业务实现（B同学负责）。
 *
 * 与真实表对齐：orders 用 total_amount；支付方式与支付时间落在 payment_records；
 * refunds 只有 order_id / amount / reason / status / created_at。
 * 状态流转：PENDING_PAY → PAID → REFUNDED；PENDING_PAY → CLOSED（超时/取消）。
 * 维护：ljy
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final RefundMapper refundMapper;
    private final ReservationMapper reservationMapper;
    private final VenueService venueService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long reservationId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在");
        }
        if (reservation.getStatus() != ReservationStatus.PENDING_PAY) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "当前预约状态不可创建订单");
        }
        // 一个预约只允许一张订单（reservations 表没有 order_no 列，改为查 orders）
        Long exists = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getReservationId, reservationId));
        if (exists != null && exists > 0) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "该预约已存在订单");
        }

        LocalDateTime now = LocalDateTime.now();
        Order order = new Order();
        order.setOrderNo(generateNo("O"));
        order.setUserId(reservation.getUserId());
        order.setReservationId(reservationId);
        order.setAmount(reservation.getAmount());
        order.setStatus(OrderStatus.PENDING_PAY);
        order.setCreateTime(now);
        order.setUpdateTime(now);
        orderMapper.insert(order);

        return toVO(order, reservation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO pay(PayDTO dto) {
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, dto.getOrderNo())
                .last("LIMIT 1"));
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        if (order.getStatus() == OrderStatus.PAID) {
            return toVO(order, reservationMapper.selectById(order.getReservationId()));
        }
        if (order.getStatus() != OrderStatus.PENDING_PAY) {
            throw new BizException(ResultCode.PAY_FAILED.getCode(), "当前订单状态不可支付");
        }

        LocalDateTime now = LocalDateTime.now();
        String payMethod = (dto.getPayMethod() == null || dto.getPayMethod().isEmpty())
                ? "MOCK" : dto.getPayMethod();

        // 支付流水：payment_records(order_id, pay_no, amount, status, paid_at, created_at)
        PaymentRecord record = new PaymentRecord();
        record.setOrderId(order.getId());
        record.setTransactionNo(generateNo("T"));
        record.setAmount(order.getAmount());
        record.setPayMethod(payMethod);
        record.setStatus("SUCCESS");
        record.setPaidTime(now);
        record.setCreateTime(now);
        paymentRecordMapper.insert(record);

        order.setStatus(OrderStatus.PAID);
        order.setPayMethod(payMethod);
        order.setPaidTime(now);
        order.setUpdateTime(now);
        orderMapper.updateById(order);

        Reservation reservation = reservationMapper.selectById(order.getReservationId());
        if (reservation != null && reservation.getStatus() == ReservationStatus.PENDING_PAY) {
            reservation.setStatus(ReservationStatus.PAID);
            reservation.setUpdateTime(now);
            reservationMapper.updateById(reservation);
        }
        return toVO(order, reservation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refund(Long orderId, String reason) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        if (order.getStatus() != OrderStatus.PAID) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "仅已支付订单可退款");
        }

        LocalDateTime now = LocalDateTime.now();
        Refund refund = new Refund();
        refund.setOrderId(order.getId());
        refund.setAmount(order.getAmount());
        refund.setReason(reason);
        refund.setStatus("REFUNDED");
        refund.setRefundNo(generateNo("RF"));
        refund.setRefundTime(now);
        refund.setCreateTime(now);
        refundMapper.insert(refund);

        order.setStatus(OrderStatus.REFUNDED);
        order.setUpdateTime(now);
        orderMapper.updateById(order);

        Reservation reservation = reservationMapper.selectById(order.getReservationId());
        if (reservation != null) {
            reservation.setStatus(ReservationStatus.CANCELLED);
            reservation.setUpdateTime(now);
            reservationMapper.updateById(reservation);
        }
    }

    @Override
    public OrderVO getByOrderNo(String orderNo) {
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, orderNo)
                .last("LIMIT 1"));
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        return toVO(order, reservationMapper.selectById(order.getReservationId()));
    }

    // ==================== 私有辅助方法 ====================

    private String generateNo(String prefix) {
        return prefix + System.currentTimeMillis()
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    private OrderVO toVO(Order order, Reservation reservation) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setAmount(order.getAmount());
        vo.setStatus(order.getStatus());
        vo.setCreateTime(order.getCreateTime());
        if (reservation != null) {
            vo.setReservationDate(reservation.resolveDate());
            vo.setStartTime(reservation.resolveStartClock());
            vo.setEndTime(reservation.resolveEndClock());
            vo.setVenueName(getVenueName(reservation.getVenueId()));
        }
        return vo;
    }

    private String getVenueName(Long venueId) {
        try {
            Venue venue = venueService.getById(venueId);
            return venue != null ? venue.getName() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
