package com.campus.studyroom.review.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import com.campus.studyroom.review.dto.ReviewDTO;
import com.campus.studyroom.review.dto.ReviewVO;
import com.campus.studyroom.review.entity.VenueReview;
import com.campus.studyroom.review.mapper.VenueReviewMapper;
import com.campus.studyroom.review.service.ReviewService;
import com.campus.studyroom.review.vo.RatingCountVO;
import com.campus.studyroom.review.vo.ReviewSummaryVO;
import com.campus.studyroom.review.vo.ReviewableVO;
import com.campus.studyroom.support.CrossModuleQuery;
import com.campus.studyroom.support.CrossModuleQuery.ReservationSnapshot;
import com.campus.studyroom.support.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 场地评价实现（D同学）。
 * <p>
 * 「完成预约后才可评价」是业务校验；「一条预约只能评一次」有业务预检 +
 * 数据库唯一约束 uk_venue_reviews_reservation 两层保护 —— 并发重复提交也只会成功一条。
 */
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    /** 评价有效期：完成预约后多少天内可评价，0 表示不限制 */
    private static final int REVIEW_WINDOW_DAYS = 7;

    private final VenueReviewMapper reviewMapper;
    private final CrossModuleQuery crossModuleQuery;
    private final Clock clock;

    @Override
    @Transactional
    public void submit(Long userId, ReviewDTO dto) {
        ReservationSnapshot reservation = crossModuleQuery.findReservation(dto.getReservationId())
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在"));
        if (!Objects.equals(reservation.userId(), userId)) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "只能评价自己的预约");
        }
        if (!"COMPLETED".equals(reservation.status())) {
            throw new BizException(ResultCode.CONFLICT.getCode(),
                    "只有已完成的预约才能评价（当前状态：" + reservation.status() + "）");
        }
        if (dto.getVenueId() != null && !Objects.equals(dto.getVenueId(), reservation.venueId())) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "场地与预约不一致，请刷新后重试");
        }
        if (REVIEW_WINDOW_DAYS > 0
                && LocalDateTime.now(clock).isAfter(reservation.endAt().plusDays(REVIEW_WINDOW_DAYS))) {
            throw new BizException(ResultCode.CONFLICT.getCode(),
                    "评价有效期已过（完成后 " + REVIEW_WINDOW_DAYS + " 天内可评价）");
        }
        if (reviewMapper.countByReservation(reservation.id()) > 0) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该预约已评价，不能重复评价");
        }

        VenueReview entity = new VenueReview();
        entity.setUserId(userId);
        entity.setVenueId(reservation.venueId());
        entity.setReservationId(reservation.id());
        entity.setRating(dto.getRating());
        entity.setContent(dto.getContent());
        entity.setImages(dto.getImages());
        entity.setAnonymous(Boolean.TRUE.equals(dto.getAnonymous()));
        entity.setCreateTime(LocalDateTime.now(clock));
        try {
            reviewMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            // 并发重复提交：数据库唯一约束兜底
            throw new BizException(ResultCode.CONFLICT.getCode(), "该预约已评价，重复提交已被唯一约束拦截");
        }
    }

    @Override
    public PageVO<ReviewVO> listByVenue(Long venueId, Integer rating, Integer pageNum, Integer pageSize) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 50);
        List<ReviewVO> list = reviewMapper.selectVoByVenue(venueId, rating, size, (long) (page - 1) * size);
        list.forEach(this::maskAnonymous);
        long total = reviewMapper.countByVenue(venueId, rating);
        return PageVO.of(total, page, size, list);
    }

    @Override
    public List<ReviewVO> listMine(Long userId) {
        List<VenueReview> reviews = reviewMapper.selectList(Wrappers.<VenueReview>lambdaQuery()
                .eq(VenueReview::getUserId, userId)
                .orderByDesc(VenueReview::getCreateTime)
                .last("LIMIT 50"));
        List<ReviewVO> result = new ArrayList<>(reviews.size());
        for (VenueReview review : reviews) {
            ReviewVO vo = new ReviewVO();
            vo.setId(review.getId());
            vo.setUserId(review.getUserId());
            vo.setVenueId(review.getVenueId());
            vo.setReservationId(review.getReservationId());
            vo.setRating(review.getRating());
            vo.setContent(review.getContent());
            vo.setImages(review.getImages());
            vo.setAnonymous(review.getAnonymous());
            vo.setReply(review.getReply());
            vo.setReplyTime(review.getReplyTime());
            vo.setCreateTime(review.getCreateTime());
            vo.setVenueName(crossModuleQuery.findVenueName(review.getVenueId()));
            vo.setUsername(crossModuleQuery.findUsername(userId));
            vo.setDisplayName(Boolean.TRUE.equals(review.getAnonymous()) ? "匿名同学" : vo.getUsername());
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<ReviewableVO> listReviewable(Long userId) {
        return reviewMapper.selectReviewable(userId);
    }

    @Override
    public ReviewSummaryVO summary(Long venueId) {
        Map<Integer, Long> counts = new HashMap<>();
        for (RatingCountVO row : reviewMapper.selectRatingDistribution(venueId)) {
            counts.put(row.getRating(), row.getCnt());
        }
        List<ReviewSummaryVO.Bucket> distribution = new ArrayList<>(5);
        long total = 0;
        long weighted = 0;
        for (int rating = 1; rating <= 5; rating++) {
            long cnt = counts.getOrDefault(rating, 0L);
            distribution.add(new ReviewSummaryVO.Bucket(rating, cnt));
            total += cnt;
            weighted += cnt * rating;
        }
        ReviewSummaryVO vo = new ReviewSummaryVO();
        vo.setVenueId(venueId);
        vo.setReviewCount(total);
        vo.setAverageRating(total == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(weighted).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP));
        vo.setDistribution(distribution);
        return vo;
    }

    @Override
    @Transactional
    public void reply(Long staffId, Long reviewId, String reply) {
        if (reply == null || reply.isBlank()) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "回复内容不能为空");
        }
        int rows = reviewMapper.update(null, Wrappers.<VenueReview>lambdaUpdate()
                .eq(VenueReview::getId, reviewId)
                .set(VenueReview::getReply, reply)
                .set(VenueReview::getReplyTime, LocalDateTime.now(clock)));
        if (rows == 0) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "评价不存在");
        }
    }

    @Override
    @Transactional
    public void delete(Long userId, Long reviewId) {
        VenueReview review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "评价不存在");
        }
        if (!Objects.equals(review.getUserId(), userId)) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "只能撤回自己的评价");
        }
        reviewMapper.deleteById(reviewId);
    }

    /** 匿名评价不暴露用户名与真实姓名 */
    private void maskAnonymous(ReviewVO vo) {
        if (Boolean.TRUE.equals(vo.getAnonymous())) {
            vo.setDisplayName("匿名同学");
            vo.setUsername(null);
            vo.setRealName(null);
            return;
        }
        String display = vo.getRealName() != null && !vo.getRealName().isBlank()
                ? vo.getRealName() : vo.getUsername();
        vo.setDisplayName(display);
    }
}
