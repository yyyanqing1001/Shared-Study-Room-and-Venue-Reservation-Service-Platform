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
 * 规则：预约创建时写入 expireTime（默认 15 分钟）。到期仍未支付（PENDING_PAY）的预约，
 * 自动置为 EXPIRED，同时把关联订单置为 CLOSED，释放该时段供他人预约。
 * 每 60 秒扫描一次；生产可改为分布式定时任务（如 XXL-JOB）避免多实例重复执行。
 * 维护：ljy
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class ReservationTimeoutTask {

    private static final long SCAN_INTERVAL_MS = 60_000L;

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
                        .lt(Reservation::getExpireTime, now));
        if (timeoutList.isEmpty()) {
            return;
        }

        for (Reservation reservation : timeoutList) {
            // 1. 预约置为已过期
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservation.setUpdateTime(now);
            reservationMapper.updateById(reservation);

            // 2. 写状态日志
            ReservationLog logEntity = new ReservationLog();
            logEntity.setReservationId(reservation.getId());
            logEntity.setAction("EXPIRE");
            logEntity.setFromStatus(ReservationStatus.PENDING_PAY);
            logEntity.setToStatus(ReservationStatus.EXPIRED);
            logEntity.setRemark("超时未支付，系统自动释放");
            logEntity.setCreateTime(now);
            reservationLogMapper.insert(logEntity);

            // 3. 关联订单置为已关闭
            Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                    .eq(Order::getReservationId, reservation.getId()));
            if (order != null && order.getStatus() == OrderStatus.PENDING_PAY) {
                order.setStatus(OrderStatus.CLOSED);
                order.setUpdateTime(now);
                orderMapper.updateById(order);
            }
        }
        log.info("[预约超时释放] 本次释放 {} 条超时未支付预约", timeoutList.size());
    }
}
