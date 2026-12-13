package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 待评价预约（D同学）：只有「已完成」且没评价过的预约才会出现在这里。
 */
@Data
public class ReviewableVO {

    private Long reservationId;
    private Long venueId;
    private String venueName;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal amount;
}
