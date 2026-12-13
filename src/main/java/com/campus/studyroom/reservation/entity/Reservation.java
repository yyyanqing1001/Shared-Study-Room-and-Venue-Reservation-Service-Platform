package com.campus.studyroom.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.studyroom.common.enums.ReservationStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 预约实体（B同学负责）。对应 reservations 表，是预约状态机的载体。
 */
@Data
@TableName("reservations")
public class Reservation {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 预约编号，唯一 */
    private String reservationNo;
    /** 预约人 id */
    private Long userId;
    /** 场地 id */
    private Long venueId;
    /** 预约日期 */
    private LocalDate reservationDate;
    /** 开始时间 */
    private LocalTime startTime;
    /** 结束时间 */
    private LocalTime endTime;
    /** 预约状态 */
    private ReservationStatus status;
    /** 金额（计价快照） */
    private BigDecimal amount;
    /** 关联订单号 */
    private String orderNo;
    /** 未支付超时时间，定时任务据此释放 */
    private LocalDateTime expireTime;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
