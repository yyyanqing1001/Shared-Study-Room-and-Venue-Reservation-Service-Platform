package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class HourlyHeatVO {

    private Integer hour;
    private String label;
    private Long reservationCount;
    private BigDecimal bookedMinutes;
}
