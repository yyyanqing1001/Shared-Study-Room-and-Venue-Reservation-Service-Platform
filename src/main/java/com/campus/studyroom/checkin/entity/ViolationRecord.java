package com.campus.studyroom.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 超时 / 爽约 / 迟到 / 凭证滥用记录（对应 stdyroom.violation_records）。
 * <p>
 * 统一表里的列名与业务字段名不同，用 {@link TableField} 做映射，Java 侧仍叫 type / reason：
 * <ul>
 *   <li>{@code violation_type} ← type</li>
 *   <li>{@code description} ← reason</li>
 *   <li>{@code created_at} / {@code updated_at} ← createTime / updateTime</li>
 *   <li>{@code appeal_handler_id} ← appealHandleBy</li>
 * </ul>
 * status：EFFECTIVE 生效 / REVOKED 申诉通过撤销；appealStatus：NONE / PENDING / APPROVED / REJECTED。
 * 申诉相关列由 docs/db/d_add_appeal_reply.sql 补在统一表上（只加列，不动既有字段）。
 */
@Data
@TableName("violation_records")
public class ViolationRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long reservationId;

    /** NO_SHOW 爽约 / OVERTIME 超时未离场 / LATE 迟到 / ABUSE 凭证滥用 */
    @TableField("violation_type")
    private String type;

    @TableField("description")
    private String reason;

    private String penalty;

    /** EFFECTIVE / REVOKED */
    private String status;

    @TableField("appeal_status")
    private String appealStatus;

    @TableField("appeal_reason")
    private String appealReason;

    @TableField("appeal_time")
    private LocalDateTime appealTime;

    @TableField("appeal_handler_id")
    private Long appealHandleBy;

    @TableField("appeal_handle_remark")
    private String appealHandleRemark;

    @TableField("appeal_handle_time")
    private LocalDateTime appealHandleTime;

    @TableField("occur_time")
    private LocalDateTime occurTime;

    @TableField("created_at")
    private LocalDateTime createTime;

    @TableField("updated_at")
    private LocalDateTime updateTime;
}
