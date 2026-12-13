package com.campus.studyroom.review.vo;

import lombok.Data;

/**
 * 星级分布行（D同学）：避免用 Map 接结果，列名大小写在不同数据库下不一致。
 */
@Data
public class RatingCountVO {

    private Integer rating;

    private Long cnt;
}
