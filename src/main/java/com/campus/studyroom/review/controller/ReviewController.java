package com.campus.studyroom.review.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.review.dto.ReviewDTO;
import com.campus.studyroom.review.service.ReviewService;
import com.campus.studyroom.support.CurrentUserResolver;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 场地评价接口（D同学）。
 * <pre>
 * POST   /api/reviews                     提交评价（仅「已完成」的预约，一次一评）
 * GET    /api/reviews?venueId&rating      场地评价分页
 * GET    /api/reviews/mine                我发表的评价
 * GET    /api/reviews/reviewable          待评价预约
 * GET    /api/reviews/summary?venueId     评分汇总（平均分 + 星级分布）
 * POST   /api/reviews/{id}/reply          运营回复
 * DELETE /api/reviews/{id}                撤回自己的评价
 * </pre>
 */
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUserResolver currentUser;

    @PostMapping
    public Result<?> submit(@Valid @RequestBody ReviewDTO dto) {
        reviewService.submit(currentUser.requireUserId(), dto);
        return Result.ok();
    }

    @GetMapping
    public Result<?> listByVenue(@RequestParam Long venueId,
                                 @RequestParam(required = false) Integer rating,
                                 @RequestParam(defaultValue = "1") Integer pageNum,
                                 @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.ok(reviewService.listByVenue(venueId, rating, pageNum, pageSize));
    }

    @GetMapping("/mine")
    public Result<?> listMine() {
        return Result.ok(reviewService.listMine(currentUser.requireUserId()));
    }

    @GetMapping("/reviewable")
    public Result<?> listReviewable() {
        return Result.ok(reviewService.listReviewable(currentUser.requireUserId()));
    }

    @GetMapping("/summary")
    public Result<?> summary(@RequestParam Long venueId) {
        return Result.ok(reviewService.summary(venueId));
    }

    @PostMapping("/{id}/reply")
    public Result<?> reply(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Long staffId = currentUser.requireStaff();
        reviewService.reply(staffId, id, body.get("reply"));
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        reviewService.delete(currentUser.requireUserId(), id);
        return Result.ok();
    }
}
