package com.campus.studyroom.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水实体（B同学负责）。对应 stdyroom.payment_records。
 * 真实列：id / order_id / pay_no / amount / status / paid_at / created_at。
 * 旧字段 orderNo / transactionNo / payMethod 通过映射或标记为不落库来兼容原服务层写法。
 */
@Data
@TableName("payment_records")
public class PaymentRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联订单 id（库里是 order_id） */
    @TableField("order_id")
    private Long orderId;

    /** 支付流水号（库里是 pay_no） */
    @TableField("pay_no")
    private String transactionNo;

    private BigDecimal amount;

    /** SUCCESS / FAILED */
    private String status;

    @TableField("paid_at")
    private LocalDateTime paidTime;

    @TableField("created_at")
    private LocalDateTime createTime;

    /** 库里没有支付方式列，仅供返回体使用 */
    @TableField(exist = false)
    private String payMethod;
}
