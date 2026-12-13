package com.campus.studyroom.order.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PayDTO {

    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    private String payMethod;
}
