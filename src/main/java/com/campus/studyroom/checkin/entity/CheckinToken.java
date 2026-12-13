package com.campus.studyroom.checkin.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CheckinToken {

    private Long id;
    private Long reservationId;
    private String token;
    private LocalDateTime expireTime;
    private Boolean used;
    private LocalDateTime createTime;
}
