package com.campus.studyroom.checkin.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class HandleAppealDTO {

    @NotNull(message = "请指定是否通过申诉")
    private Boolean approved;

    private String remark;
}
