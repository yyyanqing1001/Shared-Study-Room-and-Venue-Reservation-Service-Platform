package com.campus.studyroom.checkin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CheckinDTO {

    @NotBlank(message = "签到码不能为空")
    private String token;
}
