package com.campus.studyroom.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import com.campus.studyroom.common.enums.ReservationStatus;
import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.dto.ReservationVO;
import com.campus.studyroom.reservation.entity.Reservation;
import com.campus.studyroom.reservation.entity.ReservationLog;
import com.campus.studyroom.reservation.mapper.ReservationLogMapper;
import com.campus.studyroom.reservation.mapper.ReservationMapper;
import com.campus.studyroom.reservation.service.ReservationService;
import com.campus.studyroom.venue.entity.Venue;
import com.campus.studyroom.venue.service.PriceService;
import com.campus.studyroom.venue.service.VenueService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 预约业务实现（B同学负责）。
 *
 * 与真实表对齐：reservations 用 start_time / end_time（datetime）存整段，
 * 没有 reservation_date / reservation_no / expire_time 三列，
 * 分别由 start_time、主键 id 派生，超时判定改用 created_at + 15 分钟。
 *
 * 依赖：ReservationMapper、ReservationLogMapper、PriceService（A）、VenueService（A）。
 */
@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    /** 单次预约最长 4 小时 */
    private static final int MAX_DURATION_HOURS = 4;
    /** 最多提前 7 天预约 */
    private static final int MAX_ADVANCE_DAYS = 7;
    /** 未支付超时时间（分钟），供定时任务释放 */
    private static final int PAY_TIMEOUT_MINUTES = 15;

    private final ReservationMapper reservationMapper;
    private final ReservationLogMapper reservationLogMapper;
    private final PriceService priceService;
    private final VenueService venueService;

    /** 按「场地:日期」分段加锁，防单机并发重复预约；多机部署需换 Redis 分布式锁 */
    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReservationVO create(Long userId, CreateReservationDTO dto) {
        LocalDateTime start = startOf(dto);
        LocalDateTime end = endOf(dto);
        validateTime(dto, start, end);

        Venue venue = tryGetVenue(dto.getVenueId());

        String lockKey = dto.getVenueId() + ":" + dto.getReservationDate();
        Object lock = locks.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            int conflict = reservationMapper.countOverlap(dto.getVenueId(), start, end);
            if (conflict > 0) {
                throw new BizException(ResultCode.RESERVATION_CONFLICT);
            }

            BigDecimal amount = calculateAmount(dto, venue, start, end);

            LocalDateTime now = LocalDateTime.now();
            Reservation reservation = new Reservation();
            reservation.setUserId(userId);
            reservation.setVenueId(dto.getVenueId());
            reservation.setStartTime(start);
            reservation.setEndTime(end);
            reservation.setStatus(ReservationStatus.PENDING_PAY);
            reservation.setAmount(amount);
            reservation.setVersion(0);
            reservation.setCreateTime(now);
            reservation.setUpdateTime(now);
            reservationMapper.insert(reservation);

            writeLog(reservation.getId(), null, ReservationStatus.PENDING_PAY, userId);

            return toVO(reservation, venue);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long reservationId, Long userId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在");
        }
        if (!reservation.getUserId().equals(userId)) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "无权取消他人的预约");
        }
        if (reservation.getStatus() != ReservationStatus.PENDING_PAY
                && reservation.getStatus() != ReservationStatus.PAID) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "当前状态不可取消");
        }

        ReservationStatus from = reservation.getStatus();
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);
        writeLog(reservationId, from, ReservationStatus.CANCELLED, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReservationVO update(Long reservationId, Long userId, CreateReservationDTO dto) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在");
        }
        if (!reservation.getUserId().equals(userId)) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "无权修改他人的预约");
        }
        if (reservation.getStatus() != ReservationStatus.PENDING_PAY) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "仅待支付预约可修改");
        }

        LocalDateTime start = startOf(dto);
        LocalDateTime end = endOf(dto);
        validateTime(dto, start, end);

        Venue venue = tryGetVenue(dto.getVenueId());
        String lockKey = dto.getVenueId() + ":" + dto.getReservationDate();
        Object lock = locks.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            int conflict = reservationMapper.countOverlap(dto.getVenueId(), start, end);
            if (conflict > 0) {
                throw new BizException(ResultCode.RESERVATION_CONFLICT);
            }

            BigDecimal amount = calculateAmount(dto, venue, start, end);
            reservation.setVenueId(dto.getVenueId());
            reservation.setStartTime(start);
            reservation.setEndTime(end);
            reservation.setAmount(amount);
            reservation.setUpdateTime(LocalDateTime.now());
            reservationMapper.updateById(reservation);

            writeLog(reservationId, ReservationStatus.PENDING_PAY,
                    ReservationStatus.PENDING_PAY, userId);
            return toVO(reservation, venue);
        }
    }

    @Override
    public ReservationVO getById(Long reservationId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在");
        }
        return toVO(reservation, tryGetVenue(reservation.getVenueId()));
    }

    @Override
    public List<ReservationVO> listMine(Long userId) {
        List<Reservation> list = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getUserId, userId)
                        .orderByDesc(Reservation::getCreateTime));
        List<ReservationVO> result = new ArrayList<>(list.size());
        for (Reservation reservation : list) {
            result.add(toVO(reservation, tryGetVenue(reservation.getVenueId())));
        }
        return result;
    }

    // ==================== 私有辅助方法 ====================

    private LocalDateTime startOf(CreateReservationDTO dto) {
        return LocalDateTime.of(dto.getReservationDate(), dto.getStartTime());
    }

    private LocalDateTime endOf(CreateReservationDTO dto) {
        return LocalDateTime.of(dto.getReservationDate(), dto.getEndTime());
    }

    /** 校验预约时间：开始早于结束、时长上限、提前天数 */
    private void validateTime(CreateReservationDTO dto, LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "开始时间必须早于结束时间");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes > MAX_DURATION_HOURS * 60L) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(),
                    "单次预约不能超过 " + MAX_DURATION_HOURS + " 小时");
        }
        LocalDate today = LocalDate.now();
        if (dto.getReservationDate().isBefore(today)) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "预约日期不能早于今天");
        }
        if (dto.getReservationDate().isAfter(today.plusDays(MAX_ADVANCE_DAYS))) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(),
                    "最多提前 " + MAX_ADVANCE_DAYS + " 天预约");
        }
    }

    /** 计价：调用 A 的 PriceService；无规则时用场地基准价兜底，保证本模块可独立运行 */
    private BigDecimal calculateAmount(CreateReservationDTO dto, Venue venue,
                                       LocalDateTime start, LocalDateTime end) {
        try {
            BigDecimal amount = priceService.calculate(dto.getVenueId(), start, end);
            if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0) {
                return amount.setScale(2, RoundingMode.HALF_UP);
            }
        } catch (Exception ignored) {
            // A 的计价服务异常时走下方兜底
        }
        BigDecimal basePrice = (venue != null && venue.getBasePrice() != null)
                ? venue.getBasePrice() : BigDecimal.ZERO;
        long minutes = Duration.between(start, end).toMinutes();
        BigDecimal hours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        return basePrice.multiply(hours).setScale(2, RoundingMode.HALF_UP);
    }

    /** 安全获取场地：场地服务异常时返回 null，不阻断预约主流程 */
    private Venue tryGetVenue(Long venueId) {
        try {
            return venueService.getById(venueId);
        } catch (Exception e) {
            return null;
        }
    }

    /** 写预约状态变更日志（reservation_logs 的 old_status / new_status 都是 NOT NULL） */
    private void writeLog(Long reservationId, ReservationStatus from,
                          ReservationStatus to, Long operatorId) {
        ReservationLog log = new ReservationLog();
        log.setReservationId(reservationId);
        // 首次创建没有「旧状态」，DB 该列不允许为空，用新状态占位
        log.setFromStatus(from == null ? to : from);
        log.setToStatus(to);
        log.setOperatorId(operatorId);
        log.setCreateTime(LocalDateTime.now());
        reservationLogMapper.insert(log);
    }

    /** 实体转 VO：日期与时段从 start_time / end_time 拆出来，预约号由主键派生 */
    private ReservationVO toVO(Reservation reservation, Venue venue) {
        ReservationVO vo = new ReservationVO();
        vo.setId(reservation.getId());
        vo.setReservationNo(String.format("R%06d", reservation.getId()));
        vo.setVenueId(reservation.getVenueId());
        vo.setVenueName(venue != null ? venue.getName() : null);
        vo.setReservationDate(reservation.resolveDate());
        vo.setStartTime(reservation.resolveStartClock());
        vo.setEndTime(reservation.resolveEndClock());
        vo.setStatus(reservation.getStatus());
        vo.setAmount(reservation.getAmount());
        return vo;
    }
}
