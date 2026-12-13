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
 * 依赖：OrderMapper、PaymentRecordMapper、RefundMapper、ReservationMapper、VenueService（A）。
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
        // 1. 查预约并校验状态（只有待支付预约能下单）
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在");
        }
        if (reservation.getStatus() != ReservationStatus.PENDING_PAY) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "当前预约状态不可创建订单");
        }
        if (reservation.getOrderNo() != null && !reservation.getOrderNo().isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "该预约已存在订单");
        }

        // 2. 金额取预约快照，生成订单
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

        // 3. 回写预约的订单号
        reservation.setOrderNo(order.getOrderNo());
        reservation.setUpdateTime(now);
        reservationMapper.updateById(reservation);

        return toVO(order, reservation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO pay(PayDTO dto) {
        // 1. 按订单号查询
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, dto.getOrderNo()));
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        // 2. 幂等：已支付直接返回，不重复写流水
        if (order.getStatus() == OrderStatus.PAID) {
            return toVO(order, reservationMapper.selectById(order.getReservationId()));
        }
        // 3. 只能支付待支付订单
        if (order.getStatus() != OrderStatus.PENDING_PAY) {
            throw new BizException(ResultCode.PAY_FAILED.getCode(), "当前订单状态不可支付");
        }

        LocalDateTime now = LocalDateTime.now();
        String payMethod = (dto.getPayMethod() == null || dto.getPayMethod().isEmpty())
                ? "MOCK" : dto.getPayMethod();

        // 4. 写支付流水
        PaymentRecord record = new PaymentRecord();
        record.setOrderNo(order.getOrderNo());
        record.setTransactionNo(generateNo("T"));
        record.setAmount(order.getAmount());
        record.setPayMethod(payMethod);
        record.setStatus("SUCCESS");
        record.setPaidTime(now);
        record.setCreateTime(now);
        paymentRecordMapper.insert(record);

        // 5. 更新订单为已支付
        order.setStatus(OrderStatus.PAID);
        order.setPayMethod(payMethod);
        order.setPaidTime(now);
        order.setUpdateTime(now);
        orderMapper.updateById(order);

        // 6. 同步预约状态为已支付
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
        // 1. 查订单，仅已支付可退
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        if (order.getStatus() != OrderStatus.PAID) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "仅已支付订单可退款");
        }

        LocalDateTime now = LocalDateTime.now();

        // 2. 写退款记录（模拟全额退款）
        Refund refund = new Refund();
        refund.setOrderNo(order.getOrderNo());
        refund.setRefundNo(generateNo("RF"));
        refund.setAmount(order.getAmount());
        refund.setReason(reason);
        refund.setStatus("REFUNDED");
        refund.setRefundTime(now);
        refund.setCreateTime(now);
        refundMapper.insert(refund);

        // 3. 更新订单为已退款
        order.setStatus(OrderStatus.REFUNDED);
        order.setUpdateTime(now);
        orderMapper.updateById(order);

        // 4. 关联预约同步取消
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
                .eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        return toVO(order, reservationMapper.selectById(order.getReservationId()));
    }

    // ==================== 私有辅助方法 ====================

    /** 生成业务单号：前缀 + 时间戳 + 6 位随机 */
    private String generateNo(String prefix) {
        return prefix + System.currentTimeMillis()
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    /** 实体转 VO，补充场地名称与预约时段 */
    private OrderVO toVO(Order order, Reservation reservation) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setAmount(order.getAmount());
        vo.setStatus(order.getStatus());
        vo.setCreateTime(order.getCreateTime());
        if (reservation != null) {
            vo.setReservationDate(reservation.getReservationDate());
            vo.setStartTime(reservation.getStartTime());
            vo.setEndTime(reservation.getEndTime());
            vo.setVenueName(getVenueName(reservation.getVenueId()));
        }
        return vo;
    }

    /** 安全获取场地名称：A 的场地服务未实现时返回 null，不抛异常 */
    private String getVenueName(Long venueId) {
        try {
            Venue venue = venueService.getById(venueId);
            return venue != null ? venue.getName() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
