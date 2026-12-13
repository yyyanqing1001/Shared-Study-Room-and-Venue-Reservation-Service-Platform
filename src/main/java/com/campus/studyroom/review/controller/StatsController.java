package com.campus.studyroom.review.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.review.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 运营分析接口（D同学）。所有接口都支持 from / to（yyyy-MM-dd），默认最近 30 天。
 * <pre>
 * GET /api/stats/overview
 * GET /api/stats/venue-usage     按场地聚合使用率
 * GET /api/stats/daily-trend     按日期聚合预约量
 * GET /api/stats/hourly-heat     按小时聚合热门程度（24 个小时桶）
 * GET /api/stats/hot-slots       热门开始时段 Top N
 * GET /api/stats/dashboard       一次性返回上面全部，ECharts 页面用
 * </pre>
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/overview")
    public Result<?> overview() {
        return Result.ok(statsService.overview());
    }

    @GetMapping("/venue-usage")
    public Result<?> venueUsage(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return Result.ok(statsService.venueUsage(from, to));
    }

    @GetMapping("/daily-trend")
    public Result<?> dailyTrend(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return Result.ok(statsService.dailyTrend(from, to));
    }

    @GetMapping("/hourly-heat")
    public Result<?> hourlyHeat(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return Result.ok(statsService.hourlyHeat(from, to));
    }

    @GetMapping("/hot-slots")
    public Result<?> hotSlots(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                              @RequestParam(defaultValue = "10") int limit) {
        return Result.ok(statsService.hotSlots(from, to, limit));
    }

    @GetMapping("/dashboard")
    public Result<?> dashboard(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return Result.ok(statsService.dashboard(from, to));
    }
}
