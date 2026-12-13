package com.campus.studyroom.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 通用分页返回，供签到违规列表 / 评价列表复用。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageVO<T> {

    private long total;
    private int pageNum;
    private long pageSize;
    private List<T> list;

    public static <T> PageVO<T> of(long total, int pageNum, long pageSize, List<T> list) {
        return new PageVO<>(total, pageNum, pageSize, list);
    }
}
