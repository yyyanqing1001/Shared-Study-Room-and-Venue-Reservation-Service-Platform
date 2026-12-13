package com.campus.studyroom.checkin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 违规记录查询条件（D同学）。
 */
@Data
public class ViolationQueryDTO {

    private String type;

    /** EFFECTIVE / REVOKED */
    private String status;

    /** NONE / PENDING / APPROVED / REJECTED */
    private String appealStatus;

    private Long userId;

    /** true 只看自己的 */
    private Boolean mine;

    @Min(value = 1, message = "页码从 1 开始")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页至少 1 条")
    @Max(value = 100, message = "每页最多 100 条")
    private Integer pageSize = 10;

    public long offset() {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 10 : pageSize;
        return (long) (page - 1) * size;
    }

    public long limit() {
        return pageSize == null || pageSize < 1 ? 10 : pageSize;
    }
}
