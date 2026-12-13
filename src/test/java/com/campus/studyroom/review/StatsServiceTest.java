package com.campus.studyroom.review;

import com.campus.studyroom.AbstractModuleTest;
import com.campus.studyroom.review.dto.StatsVO;
import com.campus.studyroom.review.service.StatsService;
import com.campus.studyroom.review.vo.DailyTrendVO;
import com.campus.studyroom.review.vo.DashboardVO;
import com.campus.studyroom.review.vo.HotSlotVO;
import com.campus.studyroom.review.vo.HourlyHeatVO;
import com.campus.studyroom.review.vo.VenueUsageVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 运营分析测试（D同学）：SQL 按场地 / 日期 / 小时聚合的结果是否算对。
 */
class StatsServiceTest extends AbstractModuleTest {

    @Autowired
    private StatsService statsService;

    private final LocalDate yesterday = NOW.toLocalDate().minusDays(1);
    private final LocalDate today = NOW.toLocalDate();

    @BeforeEach
    void seedReservations() {
        // 昨天 VENUE_1：10:00-12:00 已完成（120 分钟）
        reservation(USER_A, VENUE_1, yesterday, LocalTime.of(10, 0), LocalTime.of(12, 0), "COMPLETED");
        // 今天 VENUE_1：10:00-11:00 已支付（60 分钟）
        reservation(USER_A, VENUE_1, today, LocalTime.of(10, 0), LocalTime.of(11, 0), "PAID");
        // 今天 VENUE_2：14:00-16:00 已支付（120 分钟）
        reservation(USER_B, VENUE_2, today, LocalTime.of(14, 0), LocalTime.of(16, 0), "PAID");
        // 今天 VENUE_1：18:00-20:00 已取消 → 不计入统计
        reservation(USER_B, VENUE_1, today, LocalTime.of(18, 0), LocalTime.of(20, 0), "CANCELLED");
    }

    @Test
    @DisplayName("按场地聚合：笔数、分钟数、使用率")
    void venueUsage() {
        List<VenueUsageVO> usage = statsService.venueUsage(yesterday, today);

        VenueUsageVO venue1 = usage.stream().filter(v -> v.getVenueId() == VENUE_1).findFirst().orElseThrow();
        assertThat(venue1.getReservationCount()).isEqualTo(2);
        assertThat(venue1.getBookedMinutes()).isEqualByComparingTo(new BigDecimal("180"));
        assertThat(venue1.getOpenMinutesPerDay()).isEqualTo(840);
        assertThat(venue1.getDays()).isEqualTo(2);
        // 180 / (840 * 2) = 10.71%
        assertThat(venue1.getUtilizationRate()).isEqualByComparingTo(new BigDecimal("10.71"));

        VenueUsageVO venue2 = usage.stream().filter(v -> v.getVenueId() == VENUE_2).findFirst().orElseThrow();
        assertThat(venue2.getReservationCount()).isEqualTo(1);
        assertThat(venue2.getBookedMinutes()).isEqualByComparingTo(new BigDecimal("120"));
        // 120 / (720 * 2) = 8.33%
        assertThat(venue2.getUtilizationRate()).isEqualByComparingTo(new BigDecimal("8.33"));
    }

    @Test
    @DisplayName("按日期聚合：无预约的日期补 0")
    void dailyTrendFillsGaps() {
        List<DailyTrendVO> trend = statsService.dailyTrend(today.minusDays(3), today);

        assertThat(trend).hasSize(4);
        assertThat(trend.get(0).getReservationCount()).isZero();
        assertThat(trend.get(2).getReservationCount()).isEqualTo(1);
        assertThat(trend.get(2).getBookedMinutes()).isEqualByComparingTo(new BigDecimal("120"));
        assertThat(trend.get(3).getReservationCount()).isEqualTo(2);
        assertThat(trend.get(3).getBookedMinutes()).isEqualByComparingTo(new BigDecimal("180"));
    }

    @Test
    @DisplayName("按小时聚合：24 个桶，跨小时的预约会拆到多个小时")
    void hourlyHeat() {
        List<HourlyHeatVO> heat = statsService.hourlyHeat(yesterday, today);

        assertThat(heat).hasSize(24);
        assertThat(heat.get(10).getLabel()).isEqualTo("10:00");
        // 10 点：昨天 10-12 的整点 + 今天 10-11 的整点 → 2 笔 120 分钟
        assertThat(heat.get(10).getReservationCount()).isEqualTo(2);
        assertThat(heat.get(10).getBookedMinutes()).isEqualByComparingTo(new BigDecimal("120"));
        // 11 点：昨天那笔覆盖整小时，今天那笔 11:00 结束不算 → 1 笔 60 分钟
        assertThat(heat.get(11).getReservationCount()).isEqualTo(1);
        assertThat(heat.get(11).getBookedMinutes()).isEqualByComparingTo(new BigDecimal("60"));
        // 14 点：VENUE_2 的 14-16 → 60 分钟
        assertThat(heat.get(14).getBookedMinutes()).isEqualByComparingTo(new BigDecimal("60"));
        // 12 点：昨天那笔正好 12:00 结束，不算占用
        assertThat(heat.get(12).getBookedMinutes()).isEqualByComparingTo(BigDecimal.ZERO);
        // 18 点：已取消的预约不计入
        assertThat(heat.get(18).getReservationCount()).isZero();
    }

    @Test
    @DisplayName("热门时段：按开始时间统计并降序")
    void hotSlots() {
        List<HotSlotVO> slots = statsService.hotSlots(yesterday, today, 10);

        assertThat(slots).isNotEmpty();
        assertThat(slots.get(0).getLabel()).isEqualTo("10:00");
        assertThat(slots.get(0).getReservationCount()).isEqualTo(2);
        assertThat(slots.get(0).getBookedMinutes()).isEqualByComparingTo(new BigDecimal("180"));
    }

    @Test
    @DisplayName("概览：关键指标齐全")
    void overview() {
        StatsVO vo = statsService.overview();

        assertThat(vo.getTotalUsers()).isEqualTo(3);
        assertThat(vo.getTotalReservations()).isEqualTo(4);
        assertThat(vo.getTotalVenues()).isEqualTo(2);
        assertThat(vo.getTotalCheckins()).isZero();
        assertThat(vo.getTotalReviews()).isZero();
        assertThat(vo.getViolationCount()).isZero();
        assertThat(vo.getTotalRevenue()).isNotNull();
    }

    @Test
    @DisplayName("看板接口：默认最近 30 天，五块数据齐全")
    void dashboard() {
        DashboardVO vo = statsService.dashboard(null, null);

        assertThat(vo.getFrom()).isEqualTo(today.minusDays(29));
        assertThat(vo.getTo()).isEqualTo(today);
        assertThat(vo.getOverview()).isNotNull();
        assertThat(vo.getVenueUsage()).isNotEmpty();
        assertThat(vo.getDailyTrend()).hasSize(30);
        assertThat(vo.getHourlyHeat()).hasSize(24);
        assertThat(vo.getHotSlots()).isNotEmpty();
    }
}
