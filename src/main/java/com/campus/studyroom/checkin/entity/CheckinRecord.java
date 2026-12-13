package com.campus.studyroom.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 签到 / 签退记录（D同学）。
 * <p>
 * 一个预约只允许一条记录（数据库层 uk_checkin_records_reservation），
 * 签到回填 {@link #checkinTime}，签退回填 {@link #checkoutTime} 与实际在场时长。
 */
@Data
@TableName("checkin_records")
public class CheckinRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reservationId;

    private Long userId;

    private Long venueId;

    private String token;

    private LocalDateTime checkinTime;

    private LocalDateTime checkoutTime;

    private Integer stayMinutes;

    private String checkinResult;

    private String checkoutResult;

    /** QR=扫码 / MANUAL=手输码 / CHECKER=核验人员代签 */
    private String source;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
