package com.campus.studyroom.review.vo;

import com.campus.studyroom.review.dto.StatsVO;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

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
