package com.campus.studyroom.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提交评价请求（D同学）。
 * <p>reservationId 必填：评价必须挂在一条「已完成」的预约上，这是防重复评价的锚点。
 */
@Data
public class ReviewDTO {

    @NotNull(message = "预约 ID 不能为空（完成预约后才能评价）")
    private Long reservationId;

    /** 场地 ID，前端按预约带出；服务端会校验与预约是否一致 */
    private Long venueId;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分最低为 1")
    @Max(value = 5, message = "评分最高为 5")
    private Integer rating;

    @Size(max = 1000, message = "评价内容最多 1000 字")
    private String content;

    @Size(max = 1000, message = "图片地址过长")
    private String images;

    private Boolean anonymous;
}
