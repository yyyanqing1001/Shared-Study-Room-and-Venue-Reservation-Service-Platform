package com.campus.studyroom.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.studyroom.common.enums.ReservationStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约状态日志实体（B同学负责）。对应 stdyroom.reservation_logs。
 * 真实列：id / reservation_id / old_status / new_status / operator_id / created_at。
 * 旧字段 action、remark 库里没有，不落库。
 */
@Data
@TableName("reservation_logs")
public class ReservationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reservationId;

    @TableField("old_status")
    private ReservationStatus fromStatus;

    @TableField("new_status")
    private ReservationStatus toStatus;

    private Long operatorId;

    @TableField("created_at")
    private LocalDateTime createTime;

    /** 库里没有该列 */
    @TableField(exist = false)
    private String action;

    /** 库里没有该列 */
    @TableField(exist = false)
    private String remark;
}
