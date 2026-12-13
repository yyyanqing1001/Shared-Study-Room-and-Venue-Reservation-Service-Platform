package com.campus.studyroom.checkin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 签到请求（D同学）。
 * <p>
 * token 来自二维码扫描结果；source 区分扫码 / 手输 / 核验人员代签。
 */
@Data
public class CheckinDTO {

    @NotBlank(message = "签到码不能为空")
    private String token;

    @Pattern(regexp = "QR|MANUAL|CHECKER", message = "签到来源只能是 QR / MANUAL / CHECKER")
    private String source;

    public String sourceOrDefault() {
        return source == null || source.isBlank() ? "QR" : source;
    }
}
