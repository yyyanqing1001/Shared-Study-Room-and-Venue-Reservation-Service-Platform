package com.campus.studyroom.checkin.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 生成签到凭证请求（D同学）。
 */
@Data
public class GenerateTokenDTO {

    @NotNull(message = "预约 ID 不能为空")
    private Long reservationId;
}
