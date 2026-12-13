package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 场地使用率（D同学）：SQL 按场地聚合预约时长，再用营业时长折算成使用率。
 */
@Data
public class VenueUsageVO {

    private Long venueId;

    private String venueName;

    /** 区间内有效预约笔数 */
    private Long reservationCount;

    /** 区间内被预约的总分钟数 */
    private BigDecimal bookedMinutes;

    /** 营业时长（分钟/天） */
    private Integer openMinutesPerDay;

    /** 区间天数 */
    private Long days;

    /** 使用率百分比，0~100 */
    private BigDecimal utilizationRate;
}
