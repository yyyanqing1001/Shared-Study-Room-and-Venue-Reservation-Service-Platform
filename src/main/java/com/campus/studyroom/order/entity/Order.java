package com.campus.studyroom.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.studyroom.common.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体。注意：order 是 SQL 保留字，表名必须用 orders。
 */
@Data
@TableName("orders")
public class Order {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 订单号，唯一 */
    private String orderNo;
    /** 下单用户 id */
    private Long userId;
    /** 关联预约 id */
    private Long reservationId;
    /** 订单金额（取预约快照） */
    private BigDecimal amount;
    /** 订单状态 */
    private OrderStatus status;
    /** 支付方式（模拟：MOCK） */
    private String payMethod;
    /** 支付时间 */
    private LocalDateTime paidTime;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
