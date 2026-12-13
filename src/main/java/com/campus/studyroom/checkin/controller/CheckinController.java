package com.campus.studyroom.checkin.controller;

import com.campus.studyroom.checkin.dto.CheckinDTO;
import com.campus.studyroom.checkin.dto.ViolationDTO;
import com.campus.studyroom.checkin.service.CheckinService;
import com.campus.studyroom.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/checkin")
@RequiredArgsConstructor
public class CheckinController {

    private final CheckinService checkinService;

    @PostMapping("/token")
    public Result<?> generateToken(@RequestParam Long reservationId) {
        return Result.ok(checkinService.generateToken(reservationId));
    }

    @PostMapping
    public Result<?> checkin(@Valid @RequestBody CheckinDTO dto) {
        return Result.ok(checkinService.checkin(dto));
    }

    @PostMapping("/violation")
    public Result<?> violation(@Valid @RequestBody ViolationDTO dto) {
        checkinService.recordViolation(dto);
        return Result.ok();
    }
}
