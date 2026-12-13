package com.campus.studyroom.venue.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class VenueQueryDTO {

    private String keyword;
    private String type;
    private Integer minCapacity;
    private Integer maxCapacity;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer pageNum = 1;
    private Integer pageSize = 10;
}
