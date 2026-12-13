package com.campus.studyroom.reservation.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    public Result<?> create(@Valid @RequestBody CreateReservationDTO dto) {
        // TODO(B同学)：当前写死 1L 仅为联调占位。等 A同学 的 Security+JWT 接入后，
        // 改为从 SecurityContext 取当前登录用户 id，禁止信任前端传来的 userId。
        return Result.ok(reservationService.create(1L, dto));
    }

    @DeleteMapping("/{id}")
    public Result<?> cancel(@PathVariable Long id) {
        // TODO(B同学)：同上，1L 需替换为当前登录用户 id，并校验预约归属（只能取消自己的）
        reservationService.cancel(id, 1L);
        return Result.ok();
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.ok(reservationService.getById(id));
    }

    @GetMapping("/mine")
    public Result<?> listMine() {
        // TODO(B同学)：同上，1L 需替换为当前登录用户 id
        return Result.ok(reservationService.listMine(1L));
    }
}
