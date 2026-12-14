package com.campus.studyroom.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款记录实体（B同学负责）。对应 stdyroom.refunds。
 * 真实列：id / order_id / amount / reason / status / created_at。
 * 退款单号与退款时间库里没有，不落库；时间以 created_at 为准。
 */
@Data
@TableName("refunds")
public class Refund {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联订单 id（库里是 order_id） */
    @TableField("order_id")
    private Long orderId;

    private BigDecimal amount;

    private String reason;

    /** PENDING / REFUNDED / REJECTED */
    private String status;

    @TableField("created_at")
    private LocalDateTime createTime;

    /** 库里没有退款单号列 */
    @TableField(exist = false)
    private String refundNo;

    /** 库里没有退款时间列，用 created_at */
    @TableField(exist = false)
    private LocalDateTime refundTime;
}
