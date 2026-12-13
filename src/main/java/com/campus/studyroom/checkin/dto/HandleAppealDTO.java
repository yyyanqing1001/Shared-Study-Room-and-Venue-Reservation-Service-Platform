package com.campus.studyroom.checkin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 申诉处理请求（D同学，运营/核验人员使用）。
 */
@Data
public class HandleAppealDTO {

    @NotNull(message = "请选择通过或驳回")
    private Boolean approved;

    @Size(max = 255, message = "处理意见最多 255 字")
    private String remark;
}
