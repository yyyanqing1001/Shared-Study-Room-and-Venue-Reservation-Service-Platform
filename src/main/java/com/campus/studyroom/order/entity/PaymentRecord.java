package com.campus.studyroom.order.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentRecord {

    private Long id;
    private String orderNo;
    private String transactionNo;
    private BigDecimal amount;
    private String payMethod;
    private String status;
    private LocalDateTime paidTime;
    private LocalDateTime createTime;
}
