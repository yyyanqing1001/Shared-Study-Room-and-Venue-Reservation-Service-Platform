package com.campus.studyroom.review.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.review.dto.StatsVO;
import com.campus.studyroom.review.service.StatsService;
import org.springframework.stereotype.Service;

@Service
public class StatsServiceImpl implements StatsService {

    @Override
    public StatsVO overview() {
        throw new BizException("统计概览逻辑待实现");
    }
}
