package com.campus.studyroom.review.service;

import com.campus.studyroom.review.dto.StatsVO;
import com.campus.studyroom.review.vo.DailyTrendVO;
import com.campus.studyroom.review.vo.DashboardVO;
import com.campus.studyroom.review.vo.HotSlotVO;
import com.campus.studyroom.review.vo.HourlyHeatVO;
import com.campus.studyroom.review.vo.VenueUsageVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 运营分析（D同学）：按场地 / 日期 / 小时聚合使用率与热门时段。
 */
public interface StatsService {

    StatsVO overview();

    List<VenueUsageVO> venueUsage(LocalDate from, LocalDate to);

    List<DailyTrendVO> dailyTrend(LocalDate from, LocalDate to);

    List<HourlyHeatVO> hourlyHeat(LocalDate from, LocalDate to);

    List<HotSlotVO> hotSlots(LocalDate from, LocalDate to, int limit);

    DashboardVO dashboard(LocalDate from, LocalDate to);
}
