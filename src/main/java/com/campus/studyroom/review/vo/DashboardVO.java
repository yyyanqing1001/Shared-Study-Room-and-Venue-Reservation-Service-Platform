package com.campus.studyroom.review.vo;

import com.campus.studyroom.review.dto.StatsVO;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 运营分析看板（D同学）：一次请求把 ECharts 需要的五块数据全给前端。
 */
@Data
public class DashboardVO {

    private LocalDate from;

    private LocalDate to;

    private StatsVO overview;

    private List<VenueUsageVO> venueUsage;

    private List<DailyTrendVO> dailyTrend;

    private List<HourlyHeatVO> hourlyHeat;

    private List<HotSlotVO> hotSlots;
}
