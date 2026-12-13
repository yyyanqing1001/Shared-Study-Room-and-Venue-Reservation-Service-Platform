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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 预约接口（B同学负责）。
 *
 * 说明：Controller 只做参数接收与转发，业务规则全部在 ReservationServiceImpl。
 * 当前 userId 暂以 1L 占位，待 A 的 Security+JWT 接入后，统一从登录上下文获取。
 * 维护：ljy
 */
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    /** 创建预约：校验时间/场地/冲突后生成待支付预约单 */
    @PostMapping
    public Result<?> create(@Valid @RequestBody CreateReservationDTO dto) {
        // TODO(B同学)：当前写死 1L 仅为联调占位。等 A同学 的 Security+JWT 接入后，
        // 改为从 SecurityContext 取当前登录用户 id，禁止信任前端传来的 userId。
        return Result.ok(reservationService.create(1L, dto));
    }

    /** 修改预约时段（仅待支付状态可改） */
    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @Valid @RequestBody CreateReservationDTO dto) {
        return Result.ok(reservationService.update(id, 1L, dto));
    }

    /** 取消预约（校验归属与状态） */
    @DeleteMapping("/{id}")
    public Result<?> cancel(@PathVariable Long id) {
        // TODO(B同学)：同上，1L 需替换为当前登录用户 id，并校验预约归属（只能取消自己的）
        reservationService.cancel(id, 1L);
        return Result.ok();
    }

    /** 按 id 查询预约详情 */
    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.ok(reservationService.getById(id));
    }

    /** 查询当前用户的预约列表 */
    @GetMapping("/mine")
    public Result<?> listMine() {
        // TODO(B同学)：同上，1L 需替换为当前登录用户 id
        return Result.ok(reservationService.listMine(1L));
    }
}
