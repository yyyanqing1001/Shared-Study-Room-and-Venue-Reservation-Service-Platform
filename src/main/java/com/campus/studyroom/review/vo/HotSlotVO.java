package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;

@Data
public class HotSlotVO {

    private LocalTime startTime;
    private String label;
    private Long reservationCount;
    private BigDecimal bookedMinutes;
}
