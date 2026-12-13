package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 按小时的热门程度（D同学）：SQL 把每笔预约投影到 24 个小时桶里，
 * 统计每个小时覆盖到的预约笔数与占用分钟数。
 */
@Data
public class HourlyHeatVO {

    private Integer hour;

    /** 08:00 这样的展示标签 */
    private String label;

    private Long reservationCount;

    private BigDecimal bookedMinutes;
}
