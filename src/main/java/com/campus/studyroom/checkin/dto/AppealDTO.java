package com.campus.studyroom.checkin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 违规申诉请求（D同学）。
 */
@Data
public class AppealDTO {

    @NotBlank(message = "申诉理由不能为空")
    @Size(max = 500, message = "申诉理由最多 500 字")
    private String reason;
}
