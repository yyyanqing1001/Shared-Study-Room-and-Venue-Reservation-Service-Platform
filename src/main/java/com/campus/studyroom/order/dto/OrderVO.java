package com.campus.studyroom.order.dto;

import com.campus.studyroom.common.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class OrderVO {

    private Long id;
    private String orderNo;
    private String venueName;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal amount;
    private OrderStatus status;
    private LocalDateTime createTime;
}
