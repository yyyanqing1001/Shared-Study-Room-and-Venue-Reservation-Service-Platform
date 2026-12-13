package com.campus.studyroom.review.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.review.dto.ReviewDTO;
import com.campus.studyroom.review.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    public Result<?> submit(@Valid @RequestBody ReviewDTO dto) {
        // TODO: 从登录态获取当前用户 id
        reviewService.submit(1L, dto);
        return Result.ok();
    }

    @GetMapping
    public Result<?> listByVenue(@RequestParam Long venueId) {
        return Result.ok(reviewService.listByVenue(venueId));
    }
}
