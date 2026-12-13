package com.campus.studyroom.venue.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class CalendarVO {

    private LocalDate date;
    private Long venueId;
    private List<TimeSlotVO> slots;
}
