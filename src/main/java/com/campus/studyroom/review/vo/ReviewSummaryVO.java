package com.campus.studyroom.review.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ReviewSummaryVO {

    private Long venueId;
    private Long reviewCount;
    private BigDecimal averageRating;
    private List<Bucket> distribution;

    @Data
    @AllArgsConstructor
    public static class Bucket {
        private int rating;
        private long cnt;
    }
}
