package com.campus.studyroom.checkin.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CheckinRecord {

    private Long id;
    private Long reservationId;
    private Long userId;
    private String token;
    private LocalDateTime checkinTime;
    private String result;
}
