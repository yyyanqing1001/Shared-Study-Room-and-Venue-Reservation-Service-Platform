package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 每日预约趋势（D同学）。
 */
@Data
public class DailyTrendVO {

    private LocalDate date;

    private Long reservationCount;

    private BigDecimal bookedMinutes;
}
