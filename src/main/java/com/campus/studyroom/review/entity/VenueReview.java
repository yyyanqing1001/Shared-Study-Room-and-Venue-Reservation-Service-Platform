package com.campus.studyroom.review.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class VenueReview {

    private Long id;
    private Long userId;
    private Long venueId;
    private Long reservationId;
    private Integer rating;
    private String content;
    private String images;
    private LocalDateTime createTime;
}
