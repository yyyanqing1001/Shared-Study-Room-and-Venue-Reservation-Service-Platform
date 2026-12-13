package com.campus.studyroom.review.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.review.dto.ReviewDTO;
import com.campus.studyroom.review.dto.ReviewVO;
import com.campus.studyroom.review.service.ReviewService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReviewServiceImpl implements ReviewService {

    @Override
    public void submit(Long userId, ReviewDTO dto) {
        throw new BizException("提交评价逻辑待实现");
    }

    @Override
    public List<ReviewVO> listByVenue(Long venueId) {
        throw new BizException("场地评价列表逻辑待实现");
    }
}
