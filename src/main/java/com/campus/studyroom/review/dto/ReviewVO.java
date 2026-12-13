package com.campus.studyroom.review.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewVO {

    private Long id;
    private Long venueId;
    private String username;
    private String venueName;
    private Integer rating;
    private String content;
    private LocalDateTime createTime;
}
