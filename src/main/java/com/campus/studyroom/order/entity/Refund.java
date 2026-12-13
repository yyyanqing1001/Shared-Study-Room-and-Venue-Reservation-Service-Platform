package com.campus.studyroom.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款记录实体（B同学负责）。取消已支付订单时写一条，用于退款流水追溯。
 */
@Data
@TableName("refunds")
public class Refund {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 关联订单号 */
    private String orderNo;
    /** 退款单号，唯一 */
    private String refundNo;
    /** 退款金额 */
    private BigDecimal amount;
    /** 退款原因 */
    private String reason;
    /** 退款状态：REFUNDED / REJECTED */
    private String status;
    /** 退款时间 */
    private LocalDateTime refundTime;
    /** 创建时间 */
    private LocalDateTime createTime;
}
