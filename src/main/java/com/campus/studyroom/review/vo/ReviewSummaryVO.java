package com.campus.studyroom.review.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 场地评分汇总（D同学）：平均分 + 各星级分布。
 */
@Data
public class ReviewSummaryVO {

    private Long venueId;

    private BigDecimal averageRating;

    private Long reviewCount;

    private List<Bucket> distribution;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Bucket {
        private Integer rating;
        private Long count;
    }
}
