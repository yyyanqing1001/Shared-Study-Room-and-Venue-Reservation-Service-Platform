package com.campus.studyroom.checkin.dto;

import lombok.Data;

/**
 * 签退请求：签到码与预约 ID 至少填一个。
 */
@Data
public class CheckoutDTO {

    private String token;
    private Long reservationId;

    public boolean isEmpty() {
        return (token == null || token.isBlank()) && reservationId == null;
    }
}
