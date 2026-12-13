package com.campus.studyroom.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水实体（B同学负责）。每次模拟支付写一条，用于幂等与对账。
 */
@Data
@TableName("payment_records")
public class PaymentRecord {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 关联订单号 */
    private String orderNo;
    /** 交易流水号，唯一（模拟生成） */
    private String transactionNo;
    /** 支付金额 */
    private BigDecimal amount;
    /** 支付方式 */
    private String payMethod;
    /** 流水状态：SUCCESS / FAILED */
    private String status;
    /** 支付时间 */
    private LocalDateTime paidTime;
    /** 创建时间 */
    private LocalDateTime createTime;
}
