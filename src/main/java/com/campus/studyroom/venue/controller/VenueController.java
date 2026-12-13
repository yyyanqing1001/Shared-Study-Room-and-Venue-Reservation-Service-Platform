package com.campus.studyroom.venue.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.venue.dto.VenueQueryDTO;
import com.campus.studyroom.venue.service.VenueService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/venues")
@RequiredArgsConstructor
public class VenueController {

    private final VenueService venueService;

    @GetMapping
    public Result<?> list(VenueQueryDTO query) {
        return Result.ok(venueService.list(query));
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.ok(venueService.getById(id));
    }

    @GetMapping("/{id}/calendar")
    public Result<?> calendar(@PathVariable Long id, @RequestParam String date) {
        return Result.ok(venueService.getCalendar(id, date));
    }
}
