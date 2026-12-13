package com.campus.studyroom.checkin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.studyroom.checkin.dto.AppealDTO;
import com.campus.studyroom.checkin.dto.CheckinDTO;
import com.campus.studyroom.checkin.dto.CheckinVO;
import com.campus.studyroom.checkin.dto.CheckoutDTO;
import com.campus.studyroom.checkin.dto.HandleAppealDTO;
import com.campus.studyroom.checkin.dto.ViolationDTO;
import com.campus.studyroom.checkin.dto.ViolationQueryDTO;
import com.campus.studyroom.checkin.entity.CheckinRecord;
import com.campus.studyroom.checkin.entity.CheckinToken;
import com.campus.studyroom.checkin.entity.ViolationRecord;
import com.campus.studyroom.checkin.mapper.CheckinRecordMapper;
import com.campus.studyroom.checkin.mapper.CheckinTokenMapper;
import com.campus.studyroom.checkin.mapper.ViolationRecordMapper;
import com.campus.studyroom.checkin.service.CheckinService;
import com.campus.studyroom.checkin.support.CheckinProperties;
import com.campus.studyroom.checkin.support.QrCodeService;
import com.campus.studyroom.checkin.vo.CheckinQrVO;
import com.campus.studyroom.checkin.vo.ViolationVO;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import com.campus.studyroom.support.CrossModuleQuery;
import com.campus.studyroom.support.CrossModuleQuery.ReservationSnapshot;
import com.campus.studyroom.support.PageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 签到模块实现（D同学）。
 * <p>
 * 三道防线，缺一不可：
 * <ol>
 *   <li><b>一次性 token</b>：SecureRandom 生成的随机串，按时作废，二维码里不含预约 ID</li>
 *   <li><b>原子消费</b>：{@code UPDATE ... WHERE used = FALSE} 只有一次能成功 —— 防重放的真正闸门</li>
 *   <li><b>唯一约束</b>：checkin_records.reservation_id 唯一，并发重复签到在数据库层被拦下</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckinServiceImpl implements CheckinService {

    /** 允许的违规类型 */
    private static final Set<String> VIOLATION_TYPES = Set.of("NO_SHOW", "OVERTIME", "LATE", "ABUSE");

    private static final SecureRandom RANDOM = new SecureRandom();

    private final CheckinTokenMapper tokenMapper;
    private final CheckinRecordMapper recordMapper;
    private final ViolationRecordMapper violationMapper;
    private final CrossModuleQuery crossModuleQuery;
    private final QrCodeService qrCodeService;
    private final CheckinProperties properties;
    private final Clock clock;

    // ============================================================== 生成凭证

    @Override
    @Transactional
    public CheckinQrVO generateToken(Long userId, Long reservationId, boolean staff) {
        ReservationSnapshot reservation = crossModuleQuery.findReservation(reservationId)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在"));

        checkOwner(reservation, userId, staff);
        requireStatus(reservation, "PAID", "只有已支付的预约才能生成签到码");

        LocalDateTime now = now();
        LocalDateTime openAt = reservation.startAt().minusMinutes(properties.getEarlyMinutes());
        if (now.isBefore(openAt)) {
            throw new BizException(ResultCode.CONFLICT.getCode(),
                    "还没到签到时间，最早可提前 " + properties.getEarlyMinutes() + " 分钟签到");
        }
        if (now.isAfter(reservation.endAt())) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "预约已结束，无法再生成签到码");
        }
        if (recordMapper.selectByReservationId(reservationId) != null) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该预约已签到，无需重复生成签到码");
        }

        // 旧码一律作废：一个预约任何时刻只允许一张有效码
        tokenMapper.invalidateByReservation(reservationId);

        LocalDateTime expireTime = now.plusMinutes(properties.getTokenTtlMinutes());
        if (expireTime.isAfter(reservation.endAt())) {
            expireTime = reservation.endAt();
        }

        CheckinToken token = new CheckinToken();
        token.setReservationId(reservationId);
        token.setToken(randomToken());
        token.setExpireTime(expireTime);
        token.setStatus(CheckinToken.UNUSED);
        token.setCreateTime(now);
        tokenMapper.insert(token);

        String venueName = crossModuleQuery.findVenueName(reservation.venueId());

        CheckinQrVO vo = new CheckinQrVO();
        vo.setReservationId(reservationId);
        vo.setReservationNo(reservation.reservationNo());
        vo.setVenueName(venueName);
        vo.setReservationDate(reservation.reservationDate());
        vo.setStartTime(reservation.startTime());
        vo.setEndTime(reservation.endTime());
        vo.setToken(token.getToken());
        vo.setQrContent(token.getToken());
        vo.setQrImage(qrCodeService.dataUrl(token.getToken()));
        vo.setExpireTime(expireTime);
        vo.setCreateTime(now);
        return vo;
    }

    // ============================================================== 到场签到

    @Override
    @Transactional
    public CheckinVO checkin(Long userId, CheckinDTO dto, boolean staff) {
        CheckinToken token = tokenMapper.selectOne(Wrappers.<CheckinToken>lambdaQuery()
                .eq(CheckinToken::getToken, dto.getToken().trim()));
        if (token == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "签到码无效，请核对后重试");
        }
        LocalDateTime now = now();
        if (CheckinToken.USED.equals(token.getStatus())) {
            throw new BizException(ResultCode.CONFLICT.getCode(),
                    "签到码已被使用，重复扫码已被拦截（防重放）");
        }
        if (CheckinToken.EXPIRED.equals(token.getStatus())) {
            throw new BizException(ResultCode.CONFLICT.getCode(),
                    "签到码已失效，请回到预约页重新生成");
        }
        if (token.getExpireTime() != null && now.isAfter(token.getExpireTime())) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "签到码已过期，请在页面上重新生成");
        }

        ReservationSnapshot reservation = crossModuleQuery.findReservation(token.getReservationId())
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在"));
        checkOwner(reservation, userId, staff);
        requireStatus(reservation, "PAID", "当前预约状态不可签到");

        if (now.isBefore(reservation.startAt().minusMinutes(properties.getEarlyMinutes()))) {
            throw new BizException(ResultCode.CONFLICT.getCode(),
                    "不在签到时间窗内，最早可提前 " + properties.getEarlyMinutes() + " 分钟签到");
        }
        if (now.isAfter(reservation.endAt())) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "不在签到时间窗内，预约已结束");
        }
        if ("CHECKER".equals(dto.sourceOrDefault()) && !staff) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "只有核验人员可以代客签到");
        }

        // 第 1 道：写记录（reservation_id 唯一约束 → 并发重复签到直接失败）
        CheckinRecord record = new CheckinRecord();
        record.setReservationId(reservation.id());
        record.setUserId(reservation.userId());
        record.setVenueId(reservation.venueId());
        record.setToken(token.getToken());
        record.setCheckinTime(now);
        record.setStatus(CheckinRecord.CHECKED_IN);
        record.setCheckinResult("SUCCESS");
        record.setSource(dto.sourceOrDefault());
        record.setCreateTime(now);
        record.setUpdateTime(now);
        try {
            recordMapper.insert(record);
        } catch (DuplicateKeyException e) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该预约已签到，重复签到已被拦截");
        }

        // 第 2 道：原子消费 token，影响 0 行说明已被别人用掉 —— 整个事务回滚
        if (tokenMapper.consume(token.getToken()) == 0) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "签到码已被使用，重复扫码已被拦截（防重放）");
        }

        // 第 3 道：预约状态 PAID → CHECKED_IN，条件更新避免与取消等操作打架
        crossModuleQuery.updateReservationStatus(reservation.id(), "PAID", "CHECKED_IN");

        CheckinVO vo = baseVo(record, reservation);
        vo.setAction("CHECK_IN");
        vo.setStatus("CHECKED_IN");

        long lateSeconds = Duration.between(
                reservation.startAt().plusMinutes(properties.getLateGraceMinutes()), now).getSeconds();
        if (lateSeconds > 0) {
            vo.setLate(true);
            vo.setLateMinutes((int) (lateSeconds / 60 + 1));
            saveViolation(reservation.userId(), reservation.id(), "LATE",
                    "预约开始 " + properties.getLateGraceMinutes() + " 分钟后才签到，迟到约 "
                            + vo.getLateMinutes() + " 分钟",
                    "提醒一次，累计 3 次限制预约", now);
            vo.setMessage("签到成功，但已迟到约 " + vo.getLateMinutes() + " 分钟，已记录违规");
        } else {
            vo.setLate(false);
            vo.setLateMinutes(0);
            vo.setMessage("签到成功，祝你学习顺利");
        }
        vo.setSuccess(true);
        return vo;
    }

    // ============================================================== 离场签退

    @Override
    @Transactional
    public CheckinVO checkout(Long userId, CheckoutDTO dto, boolean staff) {
        if (dto == null || dto.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "请提供签到码或预约 ID");
        }
        CheckinRecord record = null;
        if (dto.getToken() != null && !dto.getToken().isBlank()) {
            CheckinToken token = tokenMapper.selectOne(Wrappers.<CheckinToken>lambdaQuery()
                    .eq(CheckinToken::getToken, dto.getToken().trim()));
            if (token == null) {
                throw new BizException(ResultCode.NOT_FOUND.getCode(), "签到码无效");
            }
            record = recordMapper.selectByReservationId(token.getReservationId());
        } else {
            record = recordMapper.selectByReservationId(dto.getReservationId());
        }
        if (record == null || record.getCheckinTime() == null) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该预约还没有签到记录，无需签退");
        }
        if (record.getCheckoutTime() != null) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该预约已签退，请勿重复操作");
        }
        ReservationSnapshot reservation = crossModuleQuery.findReservation(record.getReservationId())
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在"));
        checkOwner(reservation, userId, staff);

        LocalDateTime now = now();
        long stay = Duration.between(record.getCheckinTime(), now).toMinutes();
        int stayMinutes = (int) Math.max(stay, 0);
        long overstay = Duration.between(reservation.endAt(), now).toMinutes();
        int overstayMinutes = (int) Math.max(overstay, 0);
        String result = overstayMinutes > 0 ? "OVERTIME" : "NORMAL";

        if (recordMapper.checkoutOnce(record.getId(), now, CheckinRecord.COMPLETED) == 0) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该预约已签退，请勿重复操作");
        }
        crossModuleQuery.updateReservationStatus(reservation.id(), "CHECKED_IN", "COMPLETED");

        if (overstayMinutes > 0) {
            saveViolation(reservation.userId(), reservation.id(), "OVERTIME",
                    "超过预约结束时间 " + overstayMinutes + " 分钟才签退",
                    "记录违规并计入信用分", now);
        }

        record.setCheckoutTime(now);
        record.setStayMinutes(stayMinutes);
        record.setCheckoutResult(result);

        CheckinVO vo = baseVo(record, reservation);
        vo.setAction("CHECK_OUT");
        vo.setStatus("COMPLETED");
        vo.setOverstayMinutes(overstayMinutes);
        vo.setSuccess(true);
        vo.setMessage(overstayMinutes > 0
                ? "签退成功，但已超时 " + overstayMinutes + " 分钟，已记录违规"
                : "签退成功，本次在场 " + stayMinutes + " 分钟");
        return vo;
    }

    // ============================================================== 查询

    @Override
    public List<CheckinVO> listMyRecords(Long userId) {
        List<CheckinRecord> records = recordMapper.selectByUserId(userId, 50);
        List<CheckinVO> result = new ArrayList<>(records.size());
        for (CheckinRecord record : records) {
            ReservationSnapshot reservation = crossModuleQuery.findReservation(record.getReservationId()).orElse(null);
            CheckinVO vo = baseVo(record, reservation);
            vo.setSuccess(true);
            vo.setAction(record.getCheckoutTime() == null ? "CHECK_IN" : "CHECK_OUT");
            vo.setStatus(reservation == null ? null : reservation.status());
            result.add(vo);
        }
        return result;
    }

    @Override
    public PageVO<ViolationVO> listViolations(Long currentUserId, boolean staff, ViolationQueryDTO query) {
        ViolationQueryDTO q = query == null ? new ViolationQueryDTO() : query;
        Long userId = staff ? q.getUserId() : currentUserId;
        List<ViolationVO> list = violationMapper.selectVoPage(
                userId, q.getType(), q.getStatus(), q.getAppealStatus(), q.limit(), q.offset());
        long total = violationMapper.countVo(userId, q.getType(), q.getStatus(), q.getAppealStatus());
        return PageVO.of(total, q.getPageNum(), q.limit(), list);
    }

    // ============================================================== 违规与申诉

    @Override
    @Transactional
    public void recordViolation(ViolationDTO dto) {
        if (dto.getType() == null || !VIOLATION_TYPES.contains(dto.getType())) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(),
                    "违规类型只能是 NO_SHOW / OVERTIME / LATE / ABUSE");
        }
        Long userId = dto.getUserId();
        if (userId == null && dto.getReservationId() != null) {
            userId = crossModuleQuery.findReservation(dto.getReservationId())
                    .map(ReservationSnapshot::userId)
                    .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND.getCode(), "预约不存在"));
        }
        if (userId == null) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "用户 ID 与预约 ID 至少填一个");
        }
        ViolationRecord record = saveViolation(userId, dto.getReservationId(), dto.getType(),
                dto.getReason(), dto.getPenalty(), now());
        if (record == null) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该预约已存在同类型违规记录");
        }
    }

    @Override
    @Transactional
    public void appeal(Long userId, Long violationId, AppealDTO dto) {
        ViolationRecord record = violationMapper.selectById(violationId);
        if (record == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "违规记录不存在");
        }
        if (!Objects.equals(record.getUserId(), userId)) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "只能申诉自己的违规记录");
        }
        if ("PENDING".equals(record.getAppealStatus())) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "申诉已提交，请等待处理");
        }
        if (!"EFFECTIVE".equals(record.getStatus())) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该违规记录已撤销，无需申诉");
        }
        LocalDateTime now = now();
        int rows = violationMapper.update(null, Wrappers.<ViolationRecord>lambdaUpdate()
                .eq(ViolationRecord::getId, violationId)
                .in(ViolationRecord::getAppealStatus, "NONE", "REJECTED")
                .set(ViolationRecord::getAppealStatus, "PENDING")
                .set(ViolationRecord::getAppealReason, dto.getReason())
                .set(ViolationRecord::getAppealTime, now)
                .set(ViolationRecord::getUpdateTime, now));
        if (rows == 0) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "申诉状态已变化，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void handleAppeal(Long staffId, Long violationId, HandleAppealDTO dto) {
        ViolationRecord record = violationMapper.selectById(violationId);
        if (record == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "违规记录不存在");
        }
        if (!"PENDING".equals(record.getAppealStatus())) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "该记录没有待处理的申诉");
        }
        boolean approved = Boolean.TRUE.equals(dto.getApproved());
        LocalDateTime now = now();
        var update = Wrappers.<ViolationRecord>lambdaUpdate()
                .eq(ViolationRecord::getId, violationId)
                .eq(ViolationRecord::getAppealStatus, "PENDING")
                .set(ViolationRecord::getAppealStatus, approved ? "APPROVED" : "REJECTED")
                .set(ViolationRecord::getAppealHandleBy, staffId)
                .set(ViolationRecord::getAppealHandleRemark, dto.getRemark())
                .set(ViolationRecord::getAppealHandleTime, now)
                .set(ViolationRecord::getUpdateTime, now);
        if (approved) {
            update.set(ViolationRecord::getStatus, "REVOKED");
        }
        if (violationMapper.update(null, update) == 0) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "申诉状态已变化，请刷新后重试");
        }
    }

    // ============================================================== 定时扫描

    @Override
    @Transactional
    public int scanViolations() {
        LocalDateTime now = now();
        LocalDate today = now.toLocalDate();
        int created = 0;

        // 1) 爽约：已支付但过了「开始时间 + 宽限」还没签到
        List<ReservationSnapshot> paid = crossModuleQuery.findReservations(
                today.minusDays(1), today, List.of("PAID"));
        for (ReservationSnapshot reservation : paid) {
            LocalDateTime deadline = reservation.startAt().plusMinutes(properties.getNoShowGraceMinutes());
            if (now.isAfter(deadline)) {
                int updated = crossModuleQuery.updateReservationStatus(reservation.id(), "PAID", "EXPIRED");
                if (updated > 0 && saveViolation(reservation.userId(), reservation.id(), "NO_SHOW",
                        "预约开始后 " + properties.getNoShowGraceMinutes() + " 分钟内未签到，判定爽约",
                        "记录爽约并释放场地", now) != null) {
                    created++;
                }
            }
        }

        // 2) 超时未签退：签到记录还开着，且过了「结束时间 + 宽限」
        for (CheckinRecord record : recordMapper.selectOpenRecords()) {
            ReservationSnapshot reservation = crossModuleQuery.findReservation(record.getReservationId())
                    .orElse(null);
            if (reservation == null) {
                continue;
            }
            LocalDateTime deadline = reservation.endAt().plusMinutes(properties.getOverdueGraceMinutes());
            if (!now.isAfter(deadline)) {
                continue;
            }
            int planned = reservation.plannedMinutes();
            if (recordMapper.checkoutOnce(record.getId(), reservation.endAt(), CheckinRecord.COMPLETED) > 0) {
                crossModuleQuery.updateReservationStatus(reservation.id(), "CHECKED_IN", "COMPLETED");
                if (saveViolation(reservation.userId(), record.getReservationId(), "OVERTIME",
                        "预约结束后 " + properties.getOverdueGraceMinutes() + " 分钟内未签退，系统自动签退",
                        "记录违规并计入信用分", now) != null) {
                    created++;
                }
            }
        }
        if (created > 0) {
            log.info("签到定时扫描：本轮新增 {} 条违规记录", created);
        }
        return created;
    }

    // ============================================================== 内部方法

    private void checkOwner(ReservationSnapshot reservation, Long userId, boolean staff) {
        if (staff) {
            return;
        }
        if (!Objects.equals(reservation.userId(), userId)) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "这不是你本人的预约，无法操作");
        }
    }

    private void requireStatus(ReservationSnapshot reservation, String expected, String message) {
        if (!expected.equals(reservation.status())) {
            String desc = switch (reservation.status() == null ? "" : reservation.status()) {
                case "PENDING_PAY" -> "（待支付，请先完成支付）";
                case "CHECKED_IN" -> "（已签到）";
                case "COMPLETED" -> "（已完成）";
                case "CANCELLED" -> "（已取消）";
                case "EXPIRED" -> "（已过期/已释放）";
                default -> "";
            };
            throw new BizException(ResultCode.CONFLICT.getCode(), message + desc);
        }
    }

    private CheckinVO baseVo(CheckinRecord record, ReservationSnapshot reservation) {
        CheckinVO vo = new CheckinVO();
        vo.setReservationId(record.getReservationId());
        vo.setUserId(reservation != null ? reservation.userId() : record.getUserId());
        vo.setCheckinTime(record.getCheckinTime());
        vo.setCheckoutTime(record.getCheckoutTime());
        vo.setStayMinutes(record.resolveStayMinutes());
        if (reservation != null) {
            vo.setReservationNo(reservation.reservationNo());
            vo.setReservationDate(reservation.reservationDate());
            vo.setStartTime(reservation.startTime());
            vo.setEndTime(reservation.endTime());
            vo.setVenueName(crossModuleQuery.findVenueName(reservation.venueId()));
        }
        return vo;
    }

    /** 写入违规记录，重复（同一预约同类型）返回 null 而不抛异常 —— 定时任务可重复执行 */
    private ViolationRecord saveViolation(Long userId, Long reservationId, String type,
                                          String reason, String penalty, LocalDateTime occurTime) {
        ViolationRecord record = new ViolationRecord();
        record.setUserId(userId);
        record.setReservationId(reservationId);
        record.setType(type);
        record.setReason(reason);
        record.setPenalty(penalty);
        record.setStatus("EFFECTIVE");
        record.setAppealStatus("NONE");
        record.setOccurTime(occurTime);
        record.setCreateTime(occurTime);
        record.setUpdateTime(occurTime);
        try {
            violationMapper.insert(record);
            return record;
        } catch (DuplicateKeyException e) {
            return null;
        }
    }

    private String randomToken() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return "S" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
