package com.campus.studyroom.review.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.studyroom.checkin.entity.CheckinRecord;
import com.campus.studyroom.checkin.entity.ViolationRecord;
import com.campus.studyroom.checkin.mapper.CheckinRecordMapper;
import com.campus.studyroom.checkin.mapper.ViolationRecordMapper;
import com.campus.studyroom.review.dto.StatsVO;
import com.campus.studyroom.review.entity.VenueReview;
import com.campus.studyroom.review.mapper.VenueReviewMapper;
import com.campus.studyroom.review.service.StatsService;
import com.campus.studyroom.review.vo.DailyTrendVO;
import com.campus.studyroom.review.vo.DashboardVO;
import com.campus.studyroom.review.vo.HotSlotVO;
import com.campus.studyroom.review.vo.HourlyHeatVO;
import com.campus.studyroom.review.vo.VenueUsageVO;
import com.campus.studyroom.support.CrossModuleQuery;
import com.campus.studyroom.support.CrossModuleQuery.DailyRow;
import com.campus.studyroom.support.CrossModuleQuery.HotSlotRow;
import com.campus.studyroom.support.CrossModuleQuery.HourlyRow;
import com.campus.studyroom.support.CrossModuleQuery.VenueUsageRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运营分析实现（D同学）。
 * <p>
 * 聚合全部交给 SQL（GROUP BY 场地 / 日期 / 小时），Java 只做两件事：
 * <ul>
 *   <li>把「预约分钟数」按营业时长折成使用率</li>
 *   <li>补齐没有预约的日期 / 小时，保证 ECharts 曲线不断档</li>
 * </ul>
 * 只统计真正占用过场地的预约（PAID / CHECKED_IN / COMPLETED）。
 */
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private static final List<String> ACTIVE_STATUSES = List.of("PAID", "CHECKED_IN", "COMPLETED");
    private static final DateTimeFormatter SLOT_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int MAX_SPAN_DAYS = 366;
    private static final int DEFAULT_OPEN_MINUTES = 12 * 60;

    private final CrossModuleQuery crossModuleQuery;
    private final VenueReviewMapper reviewMapper;
    private final CheckinRecordMapper checkinRecordMapper;
    private final ViolationRecordMapper violationRecordMapper;
    private final Clock clock;

    @Override
    public StatsVO overview() {
        StatsVO vo = new StatsVO();
        vo.setTotalUsers(crossModuleQuery.countUsers());
        vo.setTotalReservations(crossModuleQuery.countReservations());
        vo.setTotalOrders(crossModuleQuery.countOrders());
        vo.setTotalRevenue(crossModuleQuery.sumPaidAmount());
        vo.setTotalVenues(crossModuleQuery.countVenues());
        vo.setTotalReviews(reviewMapper.selectCount(Wrappers.<VenueReview>lambdaQuery()));
        BigDecimal avg = reviewMapper.averageRating();
        vo.setAverageRating(avg == null ? BigDecimal.ZERO : avg.setScale(2, RoundingMode.HALF_UP));
        vo.setTotalCheckins(checkinRecordMapper.selectCount(Wrappers.<CheckinRecord>lambdaQuery()));
        vo.setViolationCount(violationRecordMapper.selectCount(Wrappers.<ViolationRecord>lambdaQuery()));
        vo.setActiveViolationCount(violationRecordMapper.selectCount(Wrappers.<ViolationRecord>lambdaQuery()
                .eq(ViolationRecord::getStatus, "EFFECTIVE")));
        vo.setPendingAppealCount(violationRecordMapper.selectCount(Wrappers.<ViolationRecord>lambdaQuery()
                .eq(ViolationRecord::getAppealStatus, "PENDING")));
        return vo;
    }

    @Override
    public List<VenueUsageVO> venueUsage(LocalDate from, LocalDate to) {
        LocalDate[] range = normalize(from, to);
        long days = ChronoUnit.DAYS.between(range[0], range[1]) + 1;
        List<VenueUsageRow> rows = crossModuleQuery.venueUsage(range[0], range[1], ACTIVE_STATUSES);
        List<VenueUsageVO> result = new ArrayList<>(rows.size());
        for (VenueUsageRow row : rows) {
            int openMinutes = openMinutesPerDay(row.openTime(), row.closeTime());
            BigDecimal booked = row.bookedMinutes() == null ? BigDecimal.ZERO : row.bookedMinutes();
            BigDecimal capacity = BigDecimal.valueOf((long) openMinutes * days);
            BigDecimal rate = capacity.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : booked.multiply(BigDecimal.valueOf(100)).divide(capacity, 2, RoundingMode.HALF_UP);

            VenueUsageVO vo = new VenueUsageVO();
            vo.setVenueId(row.venueId());
            vo.setVenueName(row.venueName());
            vo.setReservationCount(row.reservationCount());
            vo.setBookedMinutes(booked.setScale(0, RoundingMode.HALF_UP));
            vo.setOpenMinutesPerDay(openMinutes);
            vo.setDays(days);
            vo.setUtilizationRate(rate.min(BigDecimal.valueOf(100)));
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<DailyTrendVO> dailyTrend(LocalDate from, LocalDate to) {
        LocalDate[] range = normalize(from, to);
        Map<LocalDate, DailyRow> byDate = new HashMap<>();
        for (DailyRow row : crossModuleQuery.dailyTrend(range[0], range[1], ACTIVE_STATUSES)) {
            byDate.put(row.day(), row);
        }
        List<DailyTrendVO> result = new ArrayList<>();
        for (LocalDate day = range[0]; !day.isAfter(range[1]); day = day.plusDays(1)) {
            DailyRow row = byDate.get(day);
            DailyTrendVO vo = new DailyTrendVO();
            vo.setDate(day);
            vo.setReservationCount(row == null ? 0L : row.reservationCount());
            vo.setBookedMinutes(row == null ? BigDecimal.ZERO
                    : row.bookedMinutes().setScale(0, RoundingMode.HALF_UP));
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<HourlyHeatVO> hourlyHeat(LocalDate from, LocalDate to) {
        LocalDate[] range = normalize(from, to);
        Map<Integer, HourlyRow> byHour = new LinkedHashMap<>();
        for (HourlyRow row : crossModuleQuery.hourlyHeat(range[0], range[1], ACTIVE_STATUSES)) {
            byHour.put(row.hour(), row);
        }
        List<HourlyHeatVO> result = new ArrayList<>(24);
        for (int hour = 0; hour < 24; hour++) {
            HourlyRow row = byHour.get(hour);
            HourlyHeatVO vo = new HourlyHeatVO();
            vo.setHour(hour);
            vo.setLabel(String.format("%02d:00", hour));
            vo.setReservationCount(row == null ? 0L : row.reservationCount());
            vo.setBookedMinutes(row == null ? BigDecimal.ZERO
                    : row.bookedMinutes().setScale(0, RoundingMode.HALF_UP));
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<HotSlotVO> hotSlots(LocalDate from, LocalDate to, int limit) {
        LocalDate[] range = normalize(from, to);
        int size = limit <= 0 ? 10 : Math.min(limit, 50);
        List<HotSlotVO> result = new ArrayList<>();
        for (HotSlotRow row : crossModuleQuery.hotSlots(range[0], range[1], ACTIVE_STATUSES, size)) {
            HotSlotVO vo = new HotSlotVO();
            vo.setStartTime(row.startTime());
            vo.setLabel(row.startTime() == null ? "-" : row.startTime().format(SLOT_FORMAT));
            vo.setReservationCount(row.reservationCount());
            vo.setBookedMinutes(row.bookedMinutes() == null ? BigDecimal.ZERO
                    : row.bookedMinutes().setScale(0, RoundingMode.HALF_UP));
            result.add(vo);
        }
        return result;
    }

    @Override
    public DashboardVO dashboard(LocalDate from, LocalDate to) {
        LocalDate[] range = normalize(from, to);
        DashboardVO vo = new DashboardVO();
        vo.setFrom(range[0]);
        vo.setTo(range[1]);
        vo.setOverview(overview());
        vo.setVenueUsage(venueUsage(range[0], range[1]));
        vo.setDailyTrend(dailyTrend(range[0], range[1]));
        vo.setHourlyHeat(hourlyHeat(range[0], range[1]));
        vo.setHotSlots(hotSlots(range[0], range[1], 10));
        return vo;
    }

    /** 默认统计最近 30 天；跨度过大时收敛，避免一次性拉爆数据库 */
    private LocalDate[] normalize(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now(clock) : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_SPAN_DAYS) {
            start = end.minusDays(MAX_SPAN_DAYS);
        }
        return new LocalDate[]{start, end};
    }

    private int openMinutesPerDay(LocalTime open, LocalTime close) {
        if (open == null || close == null) {
            return DEFAULT_OPEN_MINUTES;
        }
        long minutes = Duration.between(open, close).toMinutes();
        if (minutes <= 0) {
            return DEFAULT_OPEN_MINUTES;
        }
        return (int) Math.min(minutes, 24 * 60);
    }
}
