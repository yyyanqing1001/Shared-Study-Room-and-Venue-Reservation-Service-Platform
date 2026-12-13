package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * 热门时段（D同学）：按预约开始时间排序的 Top N。
 */
@Data
public class HotSlotVO {

    private LocalTime startTime;

    private String label;

    private Long reservationCount;

    private BigDecimal bookedMinutes;
}
