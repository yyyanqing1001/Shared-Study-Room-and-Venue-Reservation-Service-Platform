package com.campus.studyroom.review;

import com.campus.studyroom.AbstractModuleTest;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.review.dto.ReviewDTO;
import com.campus.studyroom.review.dto.ReviewVO;
import com.campus.studyroom.review.service.ReviewService;
import com.campus.studyroom.review.vo.ReviewSummaryVO;
import com.campus.studyroom.review.vo.ReviewableVO;
import com.campus.studyroom.support.PageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 评价模块测试（D同学）：完成预约才可评价、唯一约束防重复、匿名脱敏。
 */
class ReviewServiceTest extends AbstractModuleTest {

    @Autowired
    private ReviewService reviewService;

    private ReviewDTO review(long reservationId, long venueId, int rating) {
        ReviewDTO dto = new ReviewDTO();
        dto.setReservationId(reservationId);
        dto.setVenueId(venueId);
        dto.setRating(rating);
        dto.setContent("环境安静，桌面宽敞");
        dto.setAnonymous(false);
        return dto;
    }

    @Test
    @DisplayName("已完成的预约可以评价")
    void completedReservationCanBeReviewed() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(10, 0), "COMPLETED");

        reviewService.submit(USER_A, review(rid, VENUE_1, 5));

        assertThat(countRows("venue_reviews", "reservation_id = ?", rid)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT rating FROM venue_reviews WHERE reservation_id = ?",
                Integer.class, rid)).isEqualTo(5);
    }

    @Test
    @DisplayName("没完成的预约不能评价")
    void unfinishedReservationCannotBeReviewed() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");

        assertThatThrownBy(() -> reviewService.submit(USER_A, review(rid, VENUE_1, 5)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只有已完成的预约才能评价");
    }

    @Test
    @DisplayName("同一条预约不能评价两次")
    void duplicateReviewIsRejected() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(10, 0), "COMPLETED");
        reviewService.submit(USER_A, review(rid, VENUE_1, 4));

        assertThatThrownBy(() -> reviewService.submit(USER_A, review(rid, VENUE_1, 5)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("已评价");
        assertThat(countRows("venue_reviews", "reservation_id = ?", rid)).isEqualTo(1);
    }

    @Test
    @DisplayName("并发重复提交：唯一约束只放行一条")
    void concurrentDuplicateOnlyOneInserted() throws Exception {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(10, 0), "COMPLETED");

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    reviewService.submit(USER_A, review(rid, VENUE_1, 5));
                    success.incrementAndGet();
                } catch (Exception ignored) {
                    // 重复提交被拦下属于预期
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertThat(done.await(20, TimeUnit.SECONDS)).isTrue();
        pool.shutdownNow();

        assertThat(success.get()).isEqualTo(1);
        assertThat(countRows("venue_reviews", "reservation_id = ?", rid)).isEqualTo(1);
    }

    @Test
    @DisplayName("不能评价别人的预约")
    void cannotReviewOthersReservation() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(10, 0), "COMPLETED");

        assertThatThrownBy(() -> reviewService.submit(USER_B, review(rid, VENUE_1, 5)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能评价自己的预约");
    }

    @Test
    @DisplayName("场地与预约不一致时拒绝")
    void venueMismatchIsRejected() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(10, 0), "COMPLETED");

        assertThatThrownBy(() -> reviewService.submit(USER_A, review(rid, VENUE_2, 5)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("场地与预约不一致");
    }

    @Test
    @DisplayName("待评价列表只给已完成且未评价的预约")
    void reviewableList() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(10, 0), "COMPLETED");
        todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");

        List<ReviewableVO> before = reviewService.listReviewable(USER_A);
        assertThat(before).hasSize(1);
        assertThat(before.get(0).getReservationId()).isEqualTo(rid);

        reviewService.submit(USER_A, review(rid, VENUE_1, 5));
        assertThat(reviewService.listReviewable(USER_A)).isEmpty();
    }

    @Test
    @DisplayName("匿名评价在列表里脱敏")
    void anonymousReviewIsMasked() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(10, 0), "COMPLETED");
        ReviewDTO dto = review(rid, VENUE_1, 5);
        dto.setAnonymous(true);
        reviewService.submit(USER_A, dto);

        PageVO<ReviewVO> page = reviewService.listByVenue(VENUE_1, null, 1, 10);

        assertThat(page.getTotal()).isEqualTo(1);
        ReviewVO vo = page.getList().get(0);
        assertThat(vo.getDisplayName()).isEqualTo("匿名同学");
        assertThat(vo.getUsername()).isNull();
        assertThat(vo.getRealName()).isNull();
    }

    @Test
    @DisplayName("评分汇总：平均分与星级分布")
    void summaryAggregatesRating() {
        long rid1 = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(9, 0), "COMPLETED");
        long rid2 = todayReservation(USER_B, VENUE_1, LocalTime.of(9, 0), LocalTime.of(10, 0), "COMPLETED");
        reviewService.submit(USER_A, review(rid1, VENUE_1, 5));
        reviewService.submit(USER_B, review(rid2, VENUE_1, 3));

        ReviewSummaryVO summary = reviewService.summary(VENUE_1);

        assertThat(summary.getReviewCount()).isEqualTo(2);
        assertThat(summary.getAverageRating()).isEqualByComparingTo(new BigDecimal("4.00"));
        assertThat(summary.getDistribution()).hasSize(5);
        assertThat(summary.getDistribution().get(4).getCount()).isEqualTo(1);
        assertThat(summary.getDistribution().get(2).getCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("只能撤回自己的评价")
    void onlyOwnerCanDelete() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(10, 0), "COMPLETED");
        reviewService.submit(USER_A, review(rid, VENUE_1, 4));
        long reviewId = jdbc.queryForObject("SELECT id FROM venue_reviews WHERE reservation_id = ?",
                Long.class, rid);

        assertThatThrownBy(() -> reviewService.delete(USER_B, reviewId))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能撤回自己的");
        reviewService.delete(USER_A, reviewId);
        assertThat(countRows("venue_reviews", "reservation_id = ?", rid)).isZero();
    }
}
