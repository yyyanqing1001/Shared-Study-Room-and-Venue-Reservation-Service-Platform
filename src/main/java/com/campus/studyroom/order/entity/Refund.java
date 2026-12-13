package com.campus.studyroom.order.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Refund {

    private Long id;
    private String orderNo;
    private String refundNo;
    private BigDecimal amount;
    private String reason;
    private String status;
    private LocalDateTime refundTime;
    private LocalDateTime createTime;
}
