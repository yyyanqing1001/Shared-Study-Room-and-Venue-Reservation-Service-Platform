package com.campus.studyroom.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.studyroom.common.enums.ReservationStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 预约实体（B同学负责）。对应 stdyroom.reservations。
 *
 * 真实列：id / user_id / venue_id / seat_id / start_time / end_time / amount / status /
 * version / created_at / updated_at。
 * 时段是 datetime（不是 date + time 两列），所以：
 * <ul>
 *   <li>startTime / endTime 用 LocalDateTime 存整段</li>
 *   <li>reservationDate、reservationNo、orderNo、expireTime 表里没有，标 exist=false，
 *       由服务层从 start_time / id / orders 表派生</li>
 * </ul>
 */
@Data
@TableName("reservations")
public class Reservation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long venueId;

    /** 座位 id，表里可为空；当前业务按整场地预约，不写该列 */
    @TableField(exist = false)
    private Long seatId;

    /** 开始时刻（datetime） */
    @TableField("start_time")
    private LocalDateTime startTime;

    /** 结束时刻（datetime） */
    @TableField("end_time")
    private LocalDateTime endTime;

    /** 金额（计价快照） */
    private BigDecimal amount;

    /** 预约状态 */
    private ReservationStatus status;

    /** 乐观锁版本号 */
    private Integer version;

    @TableField("created_at")
    private LocalDateTime createTime;

    @TableField("updated_at")
    private LocalDateTime updateTime;

    // ---------- 以下字段表里没有，服务层按需派生 ----------

    /** 预约编号：由 id 派生为 R000001 */
    @TableField(exist = false)
    private String reservationNo;

    /** 预约日期：由 start_time 派生 */
    @TableField(exist = false)
    private LocalDate reservationDate;

    /** 关联订单号：orders 表按 reservation_id 反查 */
    @TableField(exist = false)
    private String orderNo;

    /** 未支付超时时间：由 created_at + 15 分钟派生 */
    @TableField(exist = false)
    private LocalDateTime expireTime;

    /** 便捷方法：把日期部分取出来 */
    public LocalDate resolveDate() {
        return startTime == null ? null : startTime.toLocalDate();
    }

    /** 便捷方法：开始时刻的日内时间 */
    public LocalTime resolveStartClock() {
        return startTime == null ? null : startTime.toLocalTime();
    }

    /** 便捷方法：结束时刻的日内时间 */
    public LocalTime resolveEndClock() {
        return endTime == null ? null : endTime.toLocalTime();
    }
}
