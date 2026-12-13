package com.campus.studyroom.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.studyroom.common.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体。对应 stdyroom.orders。
 * 真实列：id / order_no / reservation_id / user_id / total_amount / status / created_at / updated_at。
 * 支付方式与支付时间落在 payment_records，这里只做展示字段（不落库）。
 */
@Data
@TableName("orders")
public class Order {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long userId;

    private Long reservationId;

    /** 库里列名是 total_amount */
    @TableField("total_amount")
    private BigDecimal amount;

    private OrderStatus status;

    /** 库里没有该列，支付流水在 payment_records */
    @TableField(exist = false)
    private String payMethod;

    /** 库里没有该列，支付时间在 payment_records.paid_at */
    @TableField(exist = false)
    private LocalDateTime paidTime;

    @TableField("created_at")
    private LocalDateTime createTime;

    @TableField("updated_at")
    private LocalDateTime updateTime;
}
