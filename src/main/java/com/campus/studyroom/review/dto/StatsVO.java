package com.campus.studyroom.review.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 运营概览指标（D同学）。
 */
@Data
public class StatsVO {

    private Long totalUsers;
    private Long totalReservations;
    private Long totalOrders;
    private BigDecimal totalRevenue;

    private Long totalVenues;
    private Long totalReviews;
    private BigDecimal averageRating;

    /** 签到记录数 */
    private Long totalCheckins;
    /** 违规总数（含已撤销） */
    private Long violationCount;
    /** 生效中的违规数 */
    private Long activeViolationCount;
    /** 待处理申诉 */
    private Long pendingAppealCount;
}
