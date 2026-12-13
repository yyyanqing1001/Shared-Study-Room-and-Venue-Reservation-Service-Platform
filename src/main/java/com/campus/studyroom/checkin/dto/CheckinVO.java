package com.campus.studyroom.checkin.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 签到 / 签退结果（D同学）。
 * 失败时 success=false，message 里带具体拒绝原因，方便前端直接展示。
 */
@Data
public class CheckinVO {

    private Long reservationId;
    private Long userId;
    private String reservationNo;
    private String venueName;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private LocalDateTime checkinTime;
    private LocalDateTime checkoutTime;
    private Integer stayMinutes;
    /** 是否迟到（签到时间晚于 开始时间 + 宽限期） */
    private Boolean late;
    private Integer lateMinutes;
    /** 签退时超出预约结束时间的分钟数 */
    private Integer overstayMinutes;
    /** 动作：CHECK_IN / CHECK_OUT */
    private String action;
    /** 预约当前状态 */
    private String status;
    private Boolean success;
    private String message;
}
