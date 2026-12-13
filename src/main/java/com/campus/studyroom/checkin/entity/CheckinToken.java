package com.campus.studyroom.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 一次性签到凭证（对应 stdyroom.checkin_tokens）。
 * <p>
 * 实际表用 {@code status} 表达生命周期，没有 used / used_time / record_id 列：
 * <ul>
 *   <li>{@code UNUSED} 未使用</li>
 *   <li>{@code USED} 已核销（签到成功）</li>
 *   <li>{@code EXPIRED} 被新码顶掉或超时作废</li>
 * </ul>
 * 防重放靠 {@code UPDATE ... WHERE token = ? AND status = 'UNUSED'} 的原子性，
 * 与列名无关，语义等价于原来的 used = FALSE。
 */
@Data
@TableName("checkin_tokens")
public class CheckinToken {

    public static final String UNUSED = "UNUSED";
    public static final String USED = "USED";
    public static final String EXPIRED = "EXPIRED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reservationId;

    /** SecureRandom 生成的随机串，二维码内容就是它，不含预约 ID */
    private String token;

    /** UNUSED / USED / EXPIRED */
    private String status;

    @TableField("expire_at")
    private LocalDateTime expireTime;

    @TableField("created_at")
    private LocalDateTime createTime;
}
