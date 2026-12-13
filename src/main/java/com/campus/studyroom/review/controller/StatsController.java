package com.campus.studyroom.review.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.review.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/overview")
    public Result<?> overview() {
        return Result.ok(statsService.overview());
    }
}
