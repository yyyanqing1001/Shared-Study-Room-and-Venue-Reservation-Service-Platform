package com.campus.studyroom.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 场地评价（对应 stdyroom.venue_reviews）。
 * <p>
 * 统一表原有列：id、reservation_id、user_id、venue_id、rating、content、created_at；
 * images / anonymous / reply / reply_time 由 docs/db/d_add_appeal_reply.sql 补列（只加列）。
 * 一条预约只能评价一次（数据库 uk_review_res 唯一约束兜底）。
 */
@Data
@TableName("venue_reviews")
public class VenueReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reservationId;

    private Long userId;

    private Long venueId;

    /** 1~5 星 */
    private Integer rating;

    private String content;

    /** 逗号分隔的图片地址 */
    private String images;

    /** 1 = 匿名展示（列表里对其他人脱敏） */
    private Boolean anonymous;

    /** 运营回复 */
    private String reply;

    @TableField("reply_time")
    private LocalDateTime replyTime;

    @TableField("created_at")
    private LocalDateTime createTime;
}
