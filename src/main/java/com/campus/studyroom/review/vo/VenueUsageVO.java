package com.campus.studyroom.review.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class VenueUsageVO {

    private Long venueId;
    private String venueName;
    private Long reservationCount;
    private BigDecimal bookedMinutes;
    private Integer openMinutesPerDay;
    private Long days;
    private BigDecimal utilizationRate;
}
