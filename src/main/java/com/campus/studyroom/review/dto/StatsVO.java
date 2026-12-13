package com.campus.studyroom.review.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class StatsVO {

    private Long totalUsers;
    private Long totalReservations;
    private Long totalOrders;
    private BigDecimal totalRevenue;
    private BigDecimal averageRating;
    private Long violationCount;
}
