package com.campus.studyroom.reservation.entity;

import com.campus.studyroom.common.enums.ReservationStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class Reservation {

    private Long id;
    private String reservationNo;
    private Long userId;
    private Long venueId;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private ReservationStatus status;
    private BigDecimal amount;
    private String orderNo;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
