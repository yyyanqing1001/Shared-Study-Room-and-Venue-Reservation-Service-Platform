package com.campus.studyroom.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.studyroom.common.enums.ReservationStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reservation_logs")
public class ReservationLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long reservationId;
    private String action;
    private ReservationStatus fromStatus;
    private ReservationStatus toStatus;
    private Long operatorId;
    private String remark;
    private LocalDateTime createTime;
}
