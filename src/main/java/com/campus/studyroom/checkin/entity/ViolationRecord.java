package com.campus.studyroom.checkin.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ViolationRecord {

    private Long id;
    private Long userId;
    private Long reservationId;
    private String type;
    private String reason;
    private String penalty;
    private LocalDateTime createTime;
}
