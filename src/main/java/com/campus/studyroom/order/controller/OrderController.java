package com.campus.studyroom.order.controller;

import com.campus.studyroom.common.Result;
import com.campus.studyroom.order.dto.PayDTO;
import com.campus.studyroom.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口（B同学负责）。
 * 前端顺序：createReservation → 拿 id → createOrder → 订单页 pay / refund。
 * 维护：ljy
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public Result<?> create(@RequestParam Long reservationId) {
        return Result.ok(orderService.createOrder(reservationId));
    }

    @PostMapping("/pay")
    public Result<?> pay(@Valid @RequestBody PayDTO dto) {
        return Result.ok(orderService.pay(dto));
    }

    @PostMapping("/{id}/refund")
    public Result<?> refund(@PathVariable Long id, @RequestParam String reason) {
        orderService.refund(id, reason);
        return Result.ok();
    }

    @GetMapping("/{orderNo}")
    public Result<?> getByOrderNo(@PathVariable String orderNo) {
        return Result.ok(orderService.getByOrderNo(orderNo));
    }
}
