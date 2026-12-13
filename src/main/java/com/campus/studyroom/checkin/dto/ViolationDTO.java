package com.campus.studyroom.checkin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 人工登记违规请求（D同学，运营 / 核验人员使用）。
 */
@Data
public class ViolationDTO {

    private Long userId;

    private Long reservationId;

    @NotBlank(message = "违规类型不能为空")
    private String type;

    private String reason;

    private String penalty;
}
