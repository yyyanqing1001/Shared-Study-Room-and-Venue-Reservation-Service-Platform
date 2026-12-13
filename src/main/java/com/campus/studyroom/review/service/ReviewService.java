package com.campus.studyroom.review.service;

import com.campus.studyroom.review.dto.ReviewDTO;
import com.campus.studyroom.review.dto.ReviewVO;

import java.util.List;

public interface ReviewService {

    void submit(Long userId, ReviewDTO dto);

    List<ReviewVO> listByVenue(Long venueId);
}
