package com.campus.studyroom.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 签到 / 签退记录（对应 stdyroom.checkin_records）。
 * <p>
 * 实际表只有 6 列：id、reservation_id、checkin_time、checkout_time、status、created_at。
 * 其余展示字段（userId / venueId / 在场时长 / 来源 / 结果）不落库，
 * 用 {@link TableField}(exist = false) 承载，查询时从 reservations、venues 联表派生，
 * 这样不用改小组统一建的表。
 */
@Data
@TableName("checkin_records")
public class CheckinRecord {

    public static final String CHECKED_IN = "CHECKED_IN";
    public static final String COMPLETED = "COMPLETED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reservationId;

    @TableField("checkin_time")
    private LocalDateTime checkinTime;

    @TableField("checkout_time")
    private LocalDateTime checkoutTime;

    /** CHECKED_IN 在场中 / COMPLETED 已签退 */
    private String status;

    @TableField("created_at")
    private LocalDateTime createTime;

    // ---------------------------------------------------------------- 派生字段
    // 不落库，只用于返回体与展示，避免给统一表加列。

    @TableField(exist = false)
    private Long userId;

    @TableField(exist = false)
    private Long venueId;

    @TableField(exist = false)
    private String token;

    @TableField(exist = false)
    private Integer stayMinutes;

    @TableField(exist = false)
    private String checkinResult;

    @TableField(exist = false)
    private String checkoutResult;

    /** QR=扫码 / MANUAL=手输码 / CHECKER=核验人员代签 */
    @TableField(exist = false)
    private String source;

    @TableField(exist = false)
    private LocalDateTime updateTime;

    /** 在场分钟数：优先用查询派生值，没有就按签到/签退时间现算 */
    public int resolveStayMinutes() {
        if (stayMinutes != null) {
            return stayMinutes;
        }
        if (checkinTime == null) {
            return 0;
        }
        LocalDateTime end = checkoutTime == null ? LocalDateTime.now() : checkoutTime;
        return (int) Math.max(Duration.between(checkinTime, end).toMinutes(), 0);
    }
}
