package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class ReviewableVO {

    private Long reservationId;
    private Long venueId;
    private String venueName;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal amount;
    private LocalDateTime createTime;
}
