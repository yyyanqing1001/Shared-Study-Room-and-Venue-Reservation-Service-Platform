package com.campus.studyroom.reservation.entity;

import com.campus.studyroom.common.enums.ReservationStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReservationLog {

    private Long id;
    private Long reservationId;
    private String action;
    private ReservationStatus fromStatus;
    private ReservationStatus toStatus;
    private Long operatorId;
    private String remark;
    private LocalDateTime createTime;
}
