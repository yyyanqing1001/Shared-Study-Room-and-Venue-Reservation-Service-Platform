package com.campus.studyroom.checkin;

import com.campus.studyroom.AbstractModuleTest;
import com.campus.studyroom.checkin.dto.CheckinDTO;
import com.campus.studyroom.checkin.dto.CheckoutDTO;
import com.campus.studyroom.checkin.service.CheckinService;
import com.campus.studyroom.checkin.vo.CheckinQrVO;
import com.campus.studyroom.checkin.dto.CheckinVO;
import com.campus.studyroom.common.BizException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 签到主流程测试（D同学）：一次性凭证、时间窗、防重放、并发、签退。
 */
class CheckinServiceTest extends AbstractModuleTest {

    @Autowired
    private CheckinService checkinService;

    private CheckinDTO dto(String token) {
        CheckinDTO dto = new CheckinDTO();
        dto.setToken(token);
        dto.setSource("QR");
        return dto;
    }

    @Test
    @DisplayName("生成的二维码内容是一次性随机串，不含预约 ID")
    void tokenDoesNotLeakReservationId() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 30), LocalTime.of(12, 0), "PAID");

        CheckinQrVO qr = checkinService.generateToken(USER_A, rid, false);

        assertThat(qr.getToken()).startsWith("S").hasSizeGreaterThan(20);
        assertThat(qr.getQrImage()).startsWith("data:image/png;base64,");
        assertThat(qr.getQrContent()).isEqualTo(qr.getToken());
        assertThat(qr.getQrContent()).doesNotContain(String.valueOf(rid));
        assertThat(qr.getExpireTime()).isAfter(NOW);
    }

    @Test
    @DisplayName("正常签到：写记录、消费 token、预约置为已签到")
    void checkinSucceeds() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();

        CheckinVO vo = checkinService.checkin(USER_A, dto(token), false);

        assertThat(vo.getSuccess()).isTrue();
        assertThat(vo.getAction()).isEqualTo("CHECK_IN");
        assertThat(vo.getReservationId()).isEqualTo(rid);
        assertThat(reservationStatus(rid)).isEqualTo("CHECKED_IN");
        assertThat(countRows("checkin_records", "reservation_id = ?", rid)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT used FROM checkin_tokens WHERE token = ?", Boolean.class, token))
                .isTrue();
        assertThat(jdbc.queryForObject("SELECT record_id FROM checkin_tokens WHERE token = ?", Long.class, token))
                .isNotNull();
    }

    @Test
    @DisplayName("同一张二维码重复扫码被拦下（防重放）")
    void replayIsRejected() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();
        checkinService.checkin(USER_A, dto(token), false);

        assertThatThrownBy(() -> checkinService.checkin(USER_A, dto(token), false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("已被使用");
        assertThat(countRows("checkin_records", "reservation_id = ?", rid)).isEqualTo(1);
    }

    @Test
    @DisplayName("并发扫码：20 个线程同时签到，只允许一个成功")
    void concurrentCheckinOnlyOnceSucceeds() throws Exception {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();

        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    checkinService.checkin(USER_A, dto(token), false);
                    success.incrementAndGet();
                } catch (BizException e) {
                    rejected.incrementAndGet();
                } catch (Exception ignored) {
                    rejected.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertThat(done.await(20, TimeUnit.SECONDS)).isTrue();
        pool.shutdownNow();

        assertThat(success.get()).isEqualTo(1);
        assertThat(rejected.get()).isEqualTo(threads - 1);
        assertThat(countRows("checkin_records", "reservation_id = ?", rid)).isEqualTo(1);
        assertThat(reservationStatus(rid)).isEqualTo("CHECKED_IN");
    }

    @Test
    @DisplayName("不是本人的预约，签到被拒绝")
    void otherUserCannotCheckin() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();

        assertThatThrownBy(() -> checkinService.checkin(USER_B, dto(token), false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("本人的预约");
        assertThat(reservationStatus(rid)).isEqualTo("PAID");
    }

    @Test
    @DisplayName("提前超过 30 分钟不能签到")
    void tooEarlyIsRejected() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(15, 0), LocalTime.of(17, 0), "PAID");

        assertThatThrownBy(() -> checkinService.generateToken(USER_A, rid, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("还没到签到时间");
    }

    @Test
    @DisplayName("过期的签到码不能使用")
    void expiredTokenIsRejected() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();
        jdbc.update("UPDATE checkin_tokens SET expire_time = ? WHERE token = ?",
                NOW.minusMinutes(1), token);

        assertThatThrownBy(() -> checkinService.checkin(USER_A, dto(token), false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("已过期");
    }

    @Test
    @DisplayName("未支付的预约不能生成签到码")
    void unpaidReservationCannotGenerateToken() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PENDING_PAY");

        assertThatThrownBy(() -> checkinService.generateToken(USER_A, rid, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只有已支付的预约");
    }

    @Test
    @DisplayName("重新生成签到码会作废旧码")
    void regenerateInvalidatesOldToken() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");
        String oldToken = checkinService.generateToken(USER_A, rid, false).getToken();
        String newToken = checkinService.generateToken(USER_A, rid, false).getToken();

        assertThat(newToken).isNotEqualTo(oldToken);
        assertThatThrownBy(() -> checkinService.checkin(USER_A, dto(oldToken), false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("已被使用");
        assertThat(checkinService.checkin(USER_A, dto(newToken), false).getSuccess()).isTrue();
    }

    @Test
    @DisplayName("离场签退：回填在场时长，预约置为已完成")
    void checkoutCompletesReservation() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();
        checkinService.checkin(USER_A, dto(token), false);
        // 模拟 09:15 进场，现在 10:00，应在场 45 分钟
        jdbc.update("UPDATE checkin_records SET checkin_time = ? WHERE reservation_id = ?",
                NOW.minusMinutes(45), rid);

        CheckoutDTO checkout = new CheckoutDTO();
        checkout.setReservationId(rid);
        CheckinVO vo = checkinService.checkout(USER_A, checkout, false);

        assertThat(vo.getSuccess()).isTrue();
        assertThat(vo.getAction()).isEqualTo("CHECK_OUT");
        assertThat(vo.getStayMinutes()).isEqualTo(45);
        assertThat(vo.getOverstayMinutes()).isZero();
        assertThat(reservationStatus(rid)).isEqualTo("COMPLETED");
        // 09:00 开始的预约 10:00 才签到，会记一条 LATE，但不应有 OVERTIME
        assertThat(countRows("violation_records", "reservation_id = ? AND type = 'OVERTIME'", rid)).isZero();
    }

    @Test
    @DisplayName("重复签退被拒绝")
    void doubleCheckoutIsRejected() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();
        checkinService.checkin(USER_A, dto(token), false);
        CheckoutDTO checkout = new CheckoutDTO();
        checkout.setReservationId(rid);
        checkinService.checkout(USER_A, checkout, false);

        assertThatThrownBy(() -> checkinService.checkout(USER_A, checkout, false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("已签退");
    }

    @Test
    @DisplayName("超时签退自动生成超时违规记录")
    void overtimeCheckoutCreatesViolation() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();
        checkinService.checkin(USER_A, dto(token), false);
        // 把预约结束时间改成 09:30，现在 10:00 → 超时 30 分钟
        jdbc.update("UPDATE reservations SET end_time = ? WHERE id = ?", LocalTime.of(9, 30), rid);

        CheckoutDTO checkout = new CheckoutDTO();
        checkout.setReservationId(rid);
        CheckinVO vo = checkinService.checkout(USER_A, checkout, false);

        assertThat(vo.getOverstayMinutes()).isEqualTo(30);
        assertThat(vo.getMessage()).contains("超时");
        assertThat(countRows("violation_records", "reservation_id = ? AND type = 'OVERTIME'", rid)).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT status FROM violation_records WHERE reservation_id = ? AND type = 'OVERTIME'",
                String.class, rid)).isEqualTo("EFFECTIVE");
    }

    @Test
    @DisplayName("迟到签到会记录 LATE 违规")
    void lateCheckinCreatesViolation() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(9, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();

        CheckinVO vo = checkinService.checkin(USER_A, dto(token), false);

        // 09:00 开始 + 15 分钟宽限 = 09:15，现在 10:00 → 迟到 45 分钟
        assertThat(vo.getLate()).isTrue();
        assertThat(vo.getLateMinutes()).isGreaterThanOrEqualTo(45);
        assertThat(countRows("violation_records", "reservation_id = ? AND type = 'LATE'", rid)).isEqualTo(1);
    }

    @Test
    @DisplayName("我的签到记录可查询")
    void listMyRecords() {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");
        String token = checkinService.generateToken(USER_A, rid, false).getToken();
        checkinService.checkin(USER_A, dto(token), false);

        List<CheckinVO> records = checkinService.listMyRecords(USER_A);

        assertThat(records).hasSize(1);
        assertThat(records.get(0).getVenueName()).isEqualTo("静园自习室 A101");
    }
}
