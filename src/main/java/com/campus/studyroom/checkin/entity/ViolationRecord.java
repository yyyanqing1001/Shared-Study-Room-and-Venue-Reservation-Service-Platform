package com.campus.studyroom.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 超时 / 爽约 / 违规记录（D同学），带申诉状态。
 * <p>
 * status：EFFECTIVE 生效 / REVOKED 申诉通过撤销<br>
 * appealStatus：NONE / PENDING / APPROVED / REJECTED
 */
@Data
@TableName("violation_records")
public class ViolationRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long reservationId;

    /** NO_SHOW 爽约 / OVERTIME 超时未离场 / LATE 迟到 / ABUSE 凭证滥用 */
    private String type;

    private String reason;

    private String penalty;

    private String status;

    /** 申诉状态：NONE / PENDING / APPROVED / REJECTED */
    private String appealStatus;

    private String appealReason;

    private LocalDateTime appealTime;

    private Long appealHandleBy;

    private String appealHandleRemark;

    private LocalDateTime appealHandleTime;

    private LocalDateTime occurTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
