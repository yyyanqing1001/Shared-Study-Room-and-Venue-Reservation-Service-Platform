package com.campus.studyroom.venue.entity;

import lombok.Data;

import java.time.LocalTime;

@Data
public class VenueOpeningRule {

    private Long id;
    private Long venueId;
    private Integer dayOfWeek;
    private LocalTime openTime;
    private LocalTime closeTime;
    private Boolean closed;
    private String remark;
}
