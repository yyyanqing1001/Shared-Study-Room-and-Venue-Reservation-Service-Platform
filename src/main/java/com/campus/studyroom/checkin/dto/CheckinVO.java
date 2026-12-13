package com.campus.studyroom.checkin.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CheckinVO {

    private Long reservationId;
    private Long userId;
    private LocalDateTime checkinTime;
    private Boolean success;
    private String message;
}
