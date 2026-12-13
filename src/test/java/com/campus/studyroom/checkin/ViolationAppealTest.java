package com.campus.studyroom.checkin;

import com.campus.studyroom.AbstractModuleTest;
import com.campus.studyroom.checkin.dto.AppealDTO;
import com.campus.studyroom.checkin.dto.HandleAppealDTO;
import com.campus.studyroom.checkin.dto.ViolationQueryDTO;
import com.campus.studyroom.checkin.service.CheckinService;
import com.campus.studyroom.checkin.vo.ViolationVO;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.support.PageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 超时 / 爽约扫描 + 违规申诉测试（D同学）。
 */
class ViolationAppealTest extends AbstractModuleTest {

    @Autowired
    private CheckinService checkinService;

    private long violationIdOf(long reservationId, String type) {
        return jdbc.queryForObject("SELECT id FROM violation_records WHERE reservation_id = ? AND type = ?",
                Long.class, reservationId, type);
    }

    @Test
    @DisplayName("扫描发现爽约：记 NO_SHOW 并释放预约")
    void scanMarksNoShow() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 30), LocalTime.of(11, 0), "PAID");

        int created = checkinService.scanViolations();

        assertThat(created).isEqualTo(1);
        assertThat(reservationStatus(rid)).isEqualTo("EXPIRED");
        assertThat(jdbc.queryForObject("SELECT type FROM violation_records WHERE reservation_id = ?",
                String.class, rid)).isEqualTo("NO_SHOW");
    }

    @Test
    @DisplayName("扫描对已经签到的预约不会误判爽约")
    void scanSkipsCheckedIn() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 0), LocalTime.of(11, 0), "PAID");
        jdbc.update("INSERT INTO checkin_records (reservation_id, user_id, venue_id, checkin_time, "
                        + "checkin_result, source, create_time, update_time) VALUES (?,?,?,?,?,?,?,?)",
                rid, USER_A, VENUE_1, NOW.minusMinutes(40), "SUCCESS", "QR", NOW, NOW);
        jdbc.update("UPDATE reservations SET status = 'CHECKED_IN' WHERE id = ?", rid);

        checkinService.scanViolations();

        assertThat(countRows("violation_records", "reservation_id = ? AND type = 'NO_SHOW'", rid)).isZero();
    }

    @Test
    @DisplayName("扫描发现超时未签退：自动签退并记 OVERTIME")
    void scanAutoCheckoutOverdue() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(8, 0), LocalTime.of(8, 30), "CHECKED_IN");
        jdbc.update("INSERT INTO checkin_records (reservation_id, user_id, venue_id, checkin_time, "
                        + "checkin_result, source, create_time, update_time) VALUES (?,?,?,?,?,?,?,?)",
                rid, USER_A, VENUE_1, NOW.minusHours(2), "SUCCESS", "QR", NOW, NOW);

        int created = checkinService.scanViolations();

        assertThat(created).isEqualTo(1);
        assertThat(reservationStatus(rid)).isEqualTo("COMPLETED");
        assertThat(jdbc.queryForObject("SELECT checkout_result FROM checkin_records WHERE reservation_id = ?",
                String.class, rid)).isEqualTo("AUTO_OVERTIME");
        assertThat(jdbc.queryForObject("SELECT checkout_time FROM checkin_records WHERE reservation_id = ?",
                java.time.LocalDateTime.class, rid)).isNotNull();
    }

    @Test
    @DisplayName("扫描是幂等的：重复执行不会产生重复违规")
    void scanIsIdempotent() {
        todayReservation(USER_A, VENUE_1, LocalTime.of(9, 30), LocalTime.of(11, 0), "PAID");

        assertThat(checkinService.scanViolations()).isEqualTo(1);
        assertThat(checkinService.scanViolations()).isZero();
        assertThat(countRows("violation_records", "1 = 1")).isEqualTo(1);
    }

    @Test
    @DisplayName("申诉 → 待处理 → 通过后违规撤销")
    void appealThenApprove() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 30), LocalTime.of(11, 0), "PAID");
        checkinService.scanViolations();
        long violationId = violationIdOf(rid, "NO_SHOW");

        AppealDTO appeal = new AppealDTO();
        appeal.setReason("当天突发高烧，已在医务室就诊，附诊断证明");
        checkinService.appeal(USER_A, violationId, appeal);

        assertThat(jdbc.queryForObject("SELECT appeal_status FROM violation_records WHERE id = ?",
                String.class, violationId)).isEqualTo("PENDING");

        HandleAppealDTO handle = new HandleAppealDTO();
        handle.setApproved(true);
        handle.setRemark("材料属实，撤销本次爽约");
        checkinService.handleAppeal(STAFF, violationId, handle);

        assertThat(jdbc.queryForObject("SELECT appeal_status FROM violation_records WHERE id = ?",
                String.class, violationId)).isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject("SELECT status FROM violation_records WHERE id = ?",
                String.class, violationId)).isEqualTo("REVOKED");
    }

    @Test
    @DisplayName("申诉被驳回后违规保持生效")
    void appealRejected() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 30), LocalTime.of(11, 0), "PAID");
        checkinService.scanViolations();
        long violationId = violationIdOf(rid, "NO_SHOW");

        AppealDTO appeal = new AppealDTO();
        appeal.setReason("忘记去了");
        checkinService.appeal(USER_A, violationId, appeal);

        HandleAppealDTO handle = new HandleAppealDTO();
        handle.setApproved(false);
        handle.setRemark("无正当理由");
        checkinService.handleAppeal(STAFF, violationId, handle);

        assertThat(jdbc.queryForObject("SELECT status FROM violation_records WHERE id = ?",
                String.class, violationId)).isEqualTo("EFFECTIVE");
        assertThat(jdbc.queryForObject("SELECT appeal_status FROM violation_records WHERE id = ?",
                String.class, violationId)).isEqualTo("REJECTED");
    }

    @Test
    @DisplayName("不能申诉别人的违规")
    void cannotAppealOthers() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 30), LocalTime.of(11, 0), "PAID");
        checkinService.scanViolations();
        long violationId = violationIdOf(rid, "NO_SHOW");

        AppealDTO appeal = new AppealDTO();
        appeal.setReason("这不是我的违规");

        assertThatThrownBy(() -> checkinService.appeal(USER_B, violationId, appeal))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能申诉自己的");
    }

    @Test
    @DisplayName("重复申诉被拦下")
    void doubleAppealIsRejected() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 30), LocalTime.of(11, 0), "PAID");
        checkinService.scanViolations();
        long violationId = violationIdOf(rid, "NO_SHOW");

        AppealDTO appeal = new AppealDTO();
        appeal.setReason("第一次申诉");
        checkinService.appeal(USER_A, violationId, appeal);

        assertThatThrownBy(() -> checkinService.appeal(USER_A, violationId, appeal))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("申诉已提交");
    }

    @Test
    @DisplayName("违规列表：普通用户只看自己，运营能看全部")
    void violationListScope() {
        long ridA = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 30), LocalTime.of(11, 0), "PAID");
        long ridB = todayReservation(USER_B, VENUE_2, LocalTime.of(9, 30), LocalTime.of(11, 0), "PAID");
        checkinService.scanViolations();

        PageVO<ViolationVO> mine = checkinService.listViolations(USER_A, false, new ViolationQueryDTO());
        assertThat(mine.getTotal()).isEqualTo(1);
        assertThat(mine.getList().get(0).getReservationId()).isEqualTo(ridA);
        assertThat(mine.getList().get(0).getTypeDesc()).isEqualTo("爽约未签到");

        PageVO<ViolationVO> all = checkinService.listViolations(STAFF, true, new ViolationQueryDTO());
        assertThat(all.getTotal()).isEqualTo(2);
    }
}
