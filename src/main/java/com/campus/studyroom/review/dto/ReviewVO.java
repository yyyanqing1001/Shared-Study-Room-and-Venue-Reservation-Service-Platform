package com.campus.studyroom.review.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评价展示对象（D同学），带用户名 / 场地名。
 */
@Data
public class ReviewVO {

    private Long id;
    private Long userId;
    private Long venueId;
    private Long reservationId;
    private String username;
    /** 展示名：匿名时由服务端替换成「匿名同学」 */
    private String displayName;
    private String realName;
    private String venueName;
    private Integer rating;
    private String content;
    private String images;
    private Boolean anonymous;
    private String reply;
    private LocalDateTime replyTime;
    private LocalDateTime createTime;
}
