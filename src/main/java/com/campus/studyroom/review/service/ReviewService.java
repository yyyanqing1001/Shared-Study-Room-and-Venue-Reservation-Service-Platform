package com.campus.studyroom.review.service;

import com.campus.studyroom.review.dto.ReviewDTO;
import com.campus.studyroom.review.dto.ReviewVO;
import com.campus.studyroom.review.vo.ReviewSummaryVO;
import com.campus.studyroom.review.vo.ReviewableVO;
import com.campus.studyroom.support.PageVO;

import java.util.List;

/**
 * 场地评价（D同学）。
 */
public interface ReviewService {

    /** 提交评价：必须是自己「已完成」的预约，且每条预约只能评一次 */
    void submit(Long userId, ReviewDTO dto);

    /** 场地评价分页 */
    PageVO<ReviewVO> listByVenue(Long venueId, Integer rating, Integer pageNum, Integer pageSize);

    /** 我发表过的评价 */
    List<ReviewVO> listMine(Long userId);

    /** 待评价列表（已完成且未评价的预约） */
    List<ReviewableVO> listReviewable(Long userId);

    /** 场地评分汇总 */
    ReviewSummaryVO summary(Long venueId);

    /** 运营回复 */
    void reply(Long staffId, Long reviewId, String reply);

    /** 撤回自己的评价 */
    void delete(Long userId, Long reviewId);
}
