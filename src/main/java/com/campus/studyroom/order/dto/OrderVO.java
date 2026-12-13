package com.campus.studyroom.order.dto;

import com.campus.studyroom.common.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 订单响应对象（B同学负责）。
 * 前端订单详情页与 AI 工具 queryOrder 使用，字段与前端 reservation.ts 的 OrderVO 保持一致。
 */
@Data
public class OrderVO {

    /** 订单主键 */
    private Long id;
    /** 订单号 */
    private String orderNo;
    /** 场地名称（来自关联预约的场地） */
    private String venueName;
    /** 预约日期 */
    private LocalDate reservationDate;
    /** 开始时间 */
    private LocalTime startTime;
    /** 结束时间 */
    private LocalTime endTime;
    /** 订单金额 */
    private BigDecimal amount;
    /** 订单状态：PENDING_PAY/PAID/REFUNDING/REFUNDED/CLOSED */
    private OrderStatus status;
    /** 创建时间 */
    private LocalDateTime createTime;
}
