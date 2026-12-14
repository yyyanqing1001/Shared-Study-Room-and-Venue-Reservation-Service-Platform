package com.campus.studyroom.reservation.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.service.ReservationService;
import com.campus.studyroom.support.CurrentUserResolver;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 预约接口（B同学负责）。
 * 当前登录用户由 CurrentUserResolver 解析（JWT principal → 用户 id），不再写死 1L。
 */
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;
    private final CurrentUserResolver currentUser;

    @PostMapping
    public Result<?> create(@Valid @RequestBody CreateReservationDTO dto) {
        return Result.ok(reservationService.create(currentUser.requireUserId(), dto));
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @Valid @RequestBody CreateReservationDTO dto) {
        return Result.ok(reservationService.update(id, currentUser.requireUserId(), dto));
    }

    @DeleteMapping("/{id}")
    public Result<?> cancel(@PathVariable Long id) {
        reservationService.cancel(id, currentUser.requireUserId());
        return Result.ok();
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.ok(reservationService.getById(id));
    }

    @GetMapping("/mine")
    public Result<?> listMine() {
        return Result.ok(reservationService.listMine(currentUser.requireUserId()));
    }
}
