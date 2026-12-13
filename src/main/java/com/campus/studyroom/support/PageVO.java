package com.campus.studyroom.support;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 通用分页返回（D同学新增）。
 */
@Data
@AllArgsConstructor
public class PageVO<T> {

    private long total;

    private long pageNum;

    private long pageSize;

    private List<T> list;

    public static <T> PageVO<T> of(long total, long pageNum, long pageSize, List<T> list) {
        return new PageVO<>(total, pageNum, pageSize, list);
    }
}
