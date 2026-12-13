package com.campus.studyroom.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.studyroom.common.enums.ReservationStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约状态日志实体（B同学负责）。记录每次状态变更，供审计与排查。
 */
@Data
@TableName("reservation_logs")
public class ReservationLog {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 关联预约 id */
    private Long reservationId;
    /** 动作：CREATE/UPDATE/PAY/CANCEL/EXPIRE */
    private String action;
    /** 变更前状态 */
    private ReservationStatus fromStatus;
    /** 变更后状态 */
    private ReservationStatus toStatus;
    /** 操作人 id（用户或系统） */
    private Long operatorId;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private LocalDateTime createTime;
}
