package com.campus.studyroom.venue.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;

@Data
public class TimeSlotVO {

    private LocalTime startTime;
    private LocalTime endTime;
    private Boolean available;
    private BigDecimal price;
}
