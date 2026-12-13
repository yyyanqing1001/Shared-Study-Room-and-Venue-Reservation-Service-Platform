package com.campus.studyroom.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ViolationVO {

    private Long id;
    private Long userId;
    private Long reservationId;
    private String reservationNo;
    private String venueName;
    private String username;
    private String type;
    private String reason;
    private String penalty;
    private String status;
    private String appealStatus;
    private String appealReason;
    private LocalDateTime appealTime;
    private String appealHandleRemark;
    private LocalDateTime appealHandleTime;
    private LocalDateTime occurTime;
    private LocalDateTime createTime;
}
