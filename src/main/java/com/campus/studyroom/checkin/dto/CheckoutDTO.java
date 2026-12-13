package com.campus.studyroom.checkin.dto;

import lombok.Data;

/**
 * 离场签退请求（D同学）。
 * token 与 reservationId 二选一：扫码走 token，前端列表点「签退」走 reservationId。
 */
@Data
public class CheckoutDTO {

    private String token;

    private Long reservationId;

    public boolean isEmpty() {
        return (token == null || token.isBlank()) && reservationId == null;
    }
}
