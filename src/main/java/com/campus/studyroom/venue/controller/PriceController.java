package com.campus.studyroom.venue.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.venue.service.PriceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/prices")
@RequiredArgsConstructor
public class PriceController {

    private final PriceService priceService;

    @GetMapping("/calculate")
    public Result<?> calculate(@RequestParam Long venueId,
                               @RequestParam LocalDateTime start,
                               @RequestParam LocalDateTime end) {
        return Result.ok(priceService.calculate(venueId, start, end));
    }
}
