package com.campus.studyroom.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 场地评价（D同学）。
 * <p>
 * reservation_id 上带唯一约束 uk_venue_reviews_reservation，
 * 「完成预约后才可评价」由业务校验保证，「重复评价」由数据库约束兜底。
 */
@Data
@TableName("venue_reviews")
public class VenueReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long venueId;

    private Long reservationId;

    /** 1~5 星 */
    private Integer rating;

    private String content;

    /** 逗号分隔的图片地址 */
    private String images;

    private Boolean anonymous;

    /** 运营人员回复 */
    private String reply;

    private LocalDateTime replyTime;

    private LocalDateTime createTime;
}
