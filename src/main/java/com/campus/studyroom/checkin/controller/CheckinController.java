package com.campus.studyroom.checkin.controller;

import com.campus.studyroom.checkin.dto.AppealDTO;
import com.campus.studyroom.checkin.dto.CheckinDTO;
import com.campus.studyroom.checkin.dto.CheckoutDTO;
import com.campus.studyroom.checkin.dto.GenerateTokenDTO;
import com.campus.studyroom.checkin.dto.HandleAppealDTO;
import com.campus.studyroom.checkin.dto.ViolationDTO;
import com.campus.studyroom.checkin.dto.ViolationQueryDTO;
import com.campus.studyroom.checkin.service.CheckinService;
import com.campus.studyroom.common.Result;
import com.campus.studyroom.support.CurrentUserResolver;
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
 * 签到与现场使用接口（D同学）。
 * <pre>
 * POST   /api/checkin/token                 生成一次性签到凭证 + 二维码
 * POST   /api/checkin                       到场签到（扫码/手输码）
 * POST   /api/checkin/checkout              离场签退（token 或 reservationId）
 * GET    /api/checkin/records               我的签到记录
 * GET    /api/checkin/violations            违规记录分页（运营可看全部，用户只看自己）
 * POST   /api/checkin/violations/{id}/appeal  提交申诉
 * POST   /api/checkin/violations/{id}/handle  处理申诉（运营/核验）
 * POST   /api/checkin/violation             人工登记违规（运营/核验）
 * POST   /api/checkin/scan                  手动触发超时/爽约扫描（运营/核验）
 * </pre>
 */
@RestController
@RequestMapping("/api/checkin")
@RequiredArgsConstructor
public class CheckinController {

    private final CheckinService checkinService;
    private final CurrentUserResolver currentUser;

    /** 生成签到码（二维码内容就是一次性 token，不含预约 ID） */
    @PostMapping("/token")
    public Result<?> generateToken(@Valid @RequestBody GenerateTokenDTO dto) {
        Long userId = currentUser.requireUserId();
        return Result.ok(checkinService.generateToken(userId, dto.getReservationId(), currentUser.isStaffUser()));
    }

    /** 到场签到 */
    @PostMapping
    public Result<?> checkin(@Valid @RequestBody CheckinDTO dto) {
        Long userId = currentUser.requireUserId();
        return Result.ok(checkinService.checkin(userId, dto, currentUser.isStaffUser()));
    }

    /** 离场签退 */
    @PostMapping("/checkout")
    public Result<?> checkout(@Valid @RequestBody CheckoutDTO dto) {
        Long userId = currentUser.requireUserId();
        return Result.ok(checkinService.checkout(userId, dto, currentUser.isStaffUser()));
    }

    /** 我的签到记录 */
    @GetMapping("/records")
    public Result<?> myRecords() {
        return Result.ok(checkinService.listMyRecords(currentUser.requireUserId()));
    }

    /** 违规记录分页 */
    @GetMapping("/violations")
    public Result<?> violations(ViolationQueryDTO query) {
        Long userId = currentUser.requireUserId();
        return Result.ok(checkinService.listViolations(userId, currentUser.isStaffUser(), query));
    }

    /** 提交申诉 */
    @PostMapping("/violations/{id}/appeal")
    public Result<?> appeal(@PathVariable Long id, @Valid @RequestBody AppealDTO dto) {
        checkinService.appeal(currentUser.requireUserId(), id, dto);
        return Result.ok();
    }

    /** 处理申诉（运营 / 核验人员） */
    @PostMapping("/violations/{id}/handle")
    public Result<?> handleAppeal(@PathVariable Long id, @Valid @RequestBody HandleAppealDTO dto) {
        Long staffId = currentUser.requireStaff();
        checkinService.handleAppeal(staffId, id, dto);
        return Result.ok();
    }

    /** 人工登记违规（运营 / 核验人员） */
    @PostMapping("/violation")
    public Result<?> recordViolation(@Valid @RequestBody ViolationDTO dto) {
        currentUser.requireStaff();
        checkinService.recordViolation(dto);
        return Result.ok();
    }

    /** 手动触发扫描（演示用，正常由定时任务执行） */
    @PostMapping("/scan")
    public Result<?> scan() {
        currentUser.requireStaff();
        return Result.ok(checkinService.scanViolations());
    }

    /** 兼容旧路径：用查询参数生成签到码 */
    @PostMapping("/token/legacy")
    public Result<?> generateTokenLegacy(@RequestParam Long reservationId) {
        Long userId = currentUser.requireUserId();
        return Result.ok(checkinService.generateToken(userId, reservationId, currentUser.isStaffUser()));
    }
}
