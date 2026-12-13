package com.campus.studyroom.checkin.dto;

import lombok.Data;

@Data
public class ViolationQueryDTO {

    /** 运营端可按用户筛选，普通用户忽略该字段 */
    private Long userId;
    private String type;
    private String status;
    private String appealStatus;
    private Integer pageNum = 1;
    private Integer pageSize = 10;

    public long limit() {
        int size = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 50);
        return size;
    }

    public long offset() {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        return ((long) page - 1) * limit();
    }
}
