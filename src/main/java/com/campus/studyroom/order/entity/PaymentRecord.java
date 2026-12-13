package com.campus.studyroom.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("payment_records")
public class PaymentRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private String transactionNo;
    private BigDecimal amount;
    private String payMethod;
    private String status;
    private LocalDateTime paidTime;
    private LocalDateTime createTime;
}
