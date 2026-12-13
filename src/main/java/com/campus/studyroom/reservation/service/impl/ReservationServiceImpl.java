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
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 预约业务实现（B同学负责）。
 *
 * 依赖：ReservationMapper、ReservationLogMapper、PriceService（A）、VenueService（A）。
 * 核心：时段冲突检测 + 并发控制 + 状态流转 + 日志留痕。
 * 维护：ljy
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
        // 1. 时间合法性校验
        validateTime(dto);

        // 2. 场地校验（A 的场地服务未实现时返回 null，不阻断分模块独立联调）
        Venue venue = tryGetVenue(dto.getVenueId());

        // 3. 冲突检测 + 生成预约单（加锁，保证「先查后插」原子性）
        String lockKey = dto.getVenueId() + ":" + dto.getReservationDate();
        Object lock = locks.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            int conflict = reservationMapper.countConflict(
                    dto.getVenueId(), dto.getReservationDate(), dto.getStartTime(), dto.getEndTime());
            if (conflict > 0) {
                throw new BizException(ResultCode.RESERVATION_CONFLICT);
            }

            // 4. 计价（保存快照，后续改价不影响历史单）
            BigDecimal amount = calculateAmount(dto, venue);

            // 5. 落库
            LocalDateTime now = LocalDateTime.now();
            Reservation reservation = new Reservation();
            reservation.setReservationNo(generateNo("R"));
            reservation.setUserId(userId);
            reservation.setVenueId(dto.getVenueId());
            reservation.setReservationDate(dto.getReservationDate());
            reservation.setStartTime(dto.getStartTime());
            reservation.setEndTime(dto.getEndTime());
            reservation.setStatus(ReservationStatus.PENDING_PAY);
            reservation.setAmount(amount);
            reservation.setExpireTime(now.plusMinutes(PAY_TIMEOUT_MINUTES));
            reservation.setCreateTime(now);
            reservation.setUpdateTime(now);
            reservationMapper.insert(reservation);

            // 6. 写状态日志
            writeLog(reservation.getId(), "CREATE", null, ReservationStatus.PENDING_PAY,
                    userId, "创建预约");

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
        // 归属校验：只能操作自己的预约
        if (!reservation.getUserId().equals(userId)) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "无权取消他人的预约");
        }
        // 状态校验：仅待支付/已支付可取消
        if (reservation.getStatus() != ReservationStatus.PENDING_PAY
                && reservation.getStatus() != ReservationStatus.PAID) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "当前状态不可取消");
        }

        LocalDateTime now = LocalDateTime.now();
        ReservationStatus fromStatus = reservation.getStatus();
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setUpdateTime(now);
        reservationMapper.updateById(reservation);

        // 已支付的退款由订单模块在前端订单详情页发起，这里只做状态流转
        writeLog(reservationId, "CANCEL", fromStatus, ReservationStatus.CANCELLED,
                userId, "取消预约");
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
        // 仅待支付状态可修改时段，已支付需先退款
        if (reservation.getStatus() != ReservationStatus.PENDING_PAY) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "仅待支付预约可修改");
        }
        validateTime(dto);

        Venue venue = tryGetVenue(dto.getVenueId());
        String lockKey = dto.getVenueId() + ":" + dto.getReservationDate();
        Object lock = locks.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            int conflict = reservationMapper.countConflict(
                    dto.getVenueId(), dto.getReservationDate(), dto.getStartTime(), dto.getEndTime());
            if (conflict > 0) {
                throw new BizException(ResultCode.RESERVATION_CONFLICT);
            }

            BigDecimal amount = calculateAmount(dto, venue);
            LocalDateTime now = LocalDateTime.now();
            reservation.setVenueId(dto.getVenueId());
            reservation.setReservationDate(dto.getReservationDate());
            reservation.setStartTime(dto.getStartTime());
            reservation.setEndTime(dto.getEndTime());
            reservation.setAmount(amount);
            reservation.setExpireTime(now.plusMinutes(PAY_TIMEOUT_MINUTES));
            reservation.setUpdateTime(now);
            reservationMapper.updateById(reservation);

            writeLog(reservationId, "UPDATE", ReservationStatus.PENDING_PAY,
                    ReservationStatus.PENDING_PAY, userId, "修改预约时段");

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

    /** 校验预约时间：开始早于结束、时长上限、提前天数 */
    private void validateTime(CreateReservationDTO dto) {
        LocalTime start = dto.getStartTime();
        LocalTime end = dto.getEndTime();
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

    /** 计价：调用 A 的 PriceService；未实现时用场地基础价兜底，保证本模块可独立运行 */
    private BigDecimal calculateAmount(CreateReservationDTO dto, Venue venue) {
        LocalDateTime start = LocalDateTime.of(dto.getReservationDate(), dto.getStartTime());
        LocalDateTime end = LocalDateTime.of(dto.getReservationDate(), dto.getEndTime());
        try {
            BigDecimal amount = priceService.calculate(dto.getVenueId(), start, end);
            if (amount != null) {
                return amount.setScale(2, RoundingMode.HALF_UP);
            }
        } catch (Exception ignored) {
            // A 的计价服务尚未实现，走下方兜底
        }
        BigDecimal basePrice = (venue != null && venue.getBasePrice() != null)
                ? venue.getBasePrice() : BigDecimal.ZERO;
        long minutes = Duration.between(start, end).toMinutes();
        BigDecimal hours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return basePrice.multiply(hours).setScale(2, RoundingMode.HALF_UP);
    }

    /** 安全获取场地：A 的场地服务未实现时返回 null，不抛异常 */
    private Venue tryGetVenue(Long venueId) {
        try {
            return venueService.getById(venueId);
        } catch (Exception e) {
            return null;
        }
    }

    /** 写预约状态变更日志 */
    private void writeLog(Long reservationId, String action, ReservationStatus from,
                          ReservationStatus to, Long operatorId, String remark) {
        ReservationLog log = new ReservationLog();
        log.setReservationId(reservationId);
        log.setAction(action);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperatorId(operatorId);
        log.setRemark(remark);
        log.setCreateTime(LocalDateTime.now());
        reservationLogMapper.insert(log);
    }

    /** 生成业务单号：前缀 + 时间戳 + 6 位随机 */
    private String generateNo(String prefix) {
        return prefix + System.currentTimeMillis()
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    /** 实体转 VO，填充场地名称 */
    private ReservationVO toVO(Reservation reservation, Venue venue) {
        ReservationVO vo = new ReservationVO();
        vo.setId(reservation.getId());
        vo.setReservationNo(reservation.getReservationNo());
        vo.setVenueId(reservation.getVenueId());
        vo.setVenueName(venue != null ? venue.getName() : null);
        vo.setReservationDate(reservation.getReservationDate());
        vo.setStartTime(reservation.getStartTime());
        vo.setEndTime(reservation.getEndTime());
        vo.setStatus(reservation.getStatus());
        vo.setAmount(reservation.getAmount());
        return vo;
    }
}
