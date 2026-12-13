package com.campus.studyroom.reservation.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.studyroom.common.enums.OrderStatus;
import com.campus.studyroom.common.enums.ReservationStatus;
import com.campus.studyroom.order.entity.Order;
import com.campus.studyroom.order.mapper.OrderMapper;
import com.campus.studyroom.reservation.entity.Reservation;
import com.campus.studyroom.reservation.entity.ReservationLog;
import com.campus.studyroom.reservation.mapper.ReservationLogMapper;
import com.campus.studyroom.reservation.mapper.ReservationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 超时未支付预约释放定时任务（B同学负责）。
 *
 * 规则：reservations 没有 expire_time 列，改用 created_at + 15 分钟判定；
 * 到期仍为 PENDING_PAY 的预约置为 EXPIRED，关联订单置为 CLOSED，释放时段。
 * 每 60 秒扫描一次。
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class ReservationTimeoutTask {

    private static final long SCAN_INTERVAL_MS = 60_000L;
    private static final int PAY_TIMEOUT_MINUTES = 15;

    private final ReservationMapper reservationMapper;
    private final ReservationLogMapper reservationLogMapper;
    private final OrderMapper orderMapper;

    @Scheduled(fixedDelay = SCAN_INTERVAL_MS)
    @Transactional(rollbackFor = Exception.class)
    public void releaseTimeoutReservations() {
        LocalDateTime now = LocalDateTime.now();
        List<Reservation> timeoutList = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getStatus, ReservationStatus.PENDING_PAY)
                        .lt(Reservation::getCreateTime, now.minusMinutes(PAY_TIMEOUT_MINUTES)));
        if (timeoutList.isEmpty()) {
            return;
        }

        for (Reservation reservation : timeoutList) {
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservation.setUpdateTime(now);
            reservationMapper.updateById(reservation);

            ReservationLog logEntity = new ReservationLog();
            logEntity.setReservationId(reservation.getId());
            logEntity.setFromStatus(ReservationStatus.PENDING_PAY);
            logEntity.setToStatus(ReservationStatus.EXPIRED);
            logEntity.setOperatorId(reservation.getUserId());
            logEntity.setAction("EXPIRE");
            logEntity.setRemark("超时未支付，系统自动释放");
            logEntity.setCreateTime(now);
            reservationLogMapper.insert(logEntity);

            Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                    .eq(Order::getReservationId, reservation.getId())
                    .last("LIMIT 1"));
            if (order != null && order.getStatus() == OrderStatus.PENDING_PAY) {
                order.setStatus(OrderStatus.CLOSED);
                order.setUpdateTime(now);
                orderMapper.updateById(order);
            }
        }
        log.info("[预约超时释放] 本次释放 {} 条超时未支付预约", timeoutList.size());
    }
}
