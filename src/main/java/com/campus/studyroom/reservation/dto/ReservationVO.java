package com.campus.studyroom.reservation.dto;

import com.campus.studyroom.common.enums.ReservationStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 预约响应对象（B同学负责）。
 * 前端我的预约页/详情页与 AI 工具 queryReservation 使用，字段与前端 reservation.ts 保持一致。
 */
@Data
public class ReservationVO {

    /** 预约主键 */
    private Long id;
    /** 预约编号 */
    private String reservationNo;
    /** 场地 id */
    private Long venueId;
    /** 场地名称 */
    private String venueName;
    /** 预约日期 */
    private LocalDate reservationDate;
    /** 开始时间 */
    private LocalTime startTime;
    /** 结束时间 */
    private LocalTime endTime;
    /** 预约状态：PENDING_PAY/PAID/CHECKED_IN/COMPLETED/CANCELLED/EXPIRED */
    private ReservationStatus status;
    /** 金额 */
    private BigDecimal amount;
}
