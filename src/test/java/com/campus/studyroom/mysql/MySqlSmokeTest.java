package com.campus.studyroom.mysql;

import com.campus.studyroom.checkin.dto.AppealDTO;
import com.campus.studyroom.checkin.dto.CheckinDTO;
import com.campus.studyroom.checkin.dto.CheckoutDTO;
import com.campus.studyroom.checkin.dto.HandleAppealDTO;
import com.campus.studyroom.checkin.dto.ViolationDTO;
import com.campus.studyroom.checkin.dto.ViolationQueryDTO;
import com.campus.studyroom.checkin.service.CheckinService;
import com.campus.studyroom.checkin.vo.CheckinQrVO;
import com.campus.studyroom.checkin.vo.ViolationVO;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.review.dto.ReviewDTO;
import com.campus.studyroom.review.service.ReviewService;
import com.campus.studyroom.review.service.StatsService;
import com.campus.studyroom.review.vo.DailyTrendVO;
import com.campus.studyroom.review.vo.HotSlotVO;
import com.campus.studyroom.review.vo.HourlyHeatVO;
import com.campus.studyroom.review.vo.ReviewSummaryVO;
import com.campus.studyroom.review.vo.VenueUsageVO;
import com.campus.studyroom.support.PageVO;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实 MySQL（stdyroom）冒烟：验证 D 模块的 SQL 与统一表结构真的对得上。
 * <p>
 * 走 Service 层而不是 HTTP，因为 A 同学的 SecurityConfig 目前是
 * {@code anyRequest().authenticated()} 且 UserDetailsService 仍为 TODO，
 * 任何真实请求都会 401 —— 那是 A 的模块未完成，不影响这里验证 D 的持久层。
 * <p>
 * 运行：{@code ./mvnw test -Dtest=MySqlSmokeTest}
 * 需要本机 MySQL 8 的 stdyroom 库（配置在 src/test/resources/application-mysql.properties）。
 */
@SpringBootTest
@ActiveProfiles("mysql")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MySqlSmokeTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CheckinService checkinService;
    @Autowired
    private ReviewService reviewService;
    @Autowired
    private StatsService statsService;

    private static Long userId;
    private static Long venueId;
    private static Long reservationId;
    private static String token;

    /** 清掉上一次失败可能留下的同名数据，保证测试可重复执行 */
    private void purge() {
        for (Long uid : jdbc.queryForList(
                "SELECT id FROM users WHERE username = 'd_smoke_user'", Long.class)) {
            for (Long rid : jdbc.queryForList(
                    "SELECT id FROM reservations WHERE user_id = ?", Long.class, uid)) {
                jdbc.update("DELETE FROM venue_reviews WHERE reservation_id = ?", rid);
                jdbc.update("DELETE FROM violation_records WHERE reservation_id = ?", rid);
                jdbc.update("DELETE FROM checkin_records WHERE reservation_id = ?", rid);
                jdbc.update("DELETE FROM checkin_tokens WHERE reservation_id = ?", rid);
                jdbc.update("DELETE FROM orders WHERE reservation_id = ?", rid);
                jdbc.update("DELETE FROM reservations WHERE id = ?", rid);
            }
            jdbc.update("DELETE FROM users WHERE id = ?", uid);
        }
        for (Long vid : jdbc.queryForList(
                "SELECT id FROM venues WHERE name = '冒烟测试自习室'", Long.class)) {
            jdbc.update("DELETE FROM venue_opening_rules WHERE venue_id = ?", vid);
            jdbc.update("DELETE FROM venues WHERE id = ?", vid);
        }
    }

    @Test
    @Order(1)
    void prepareDataAndGenerateToken() {
        purge();
        // 造一个人、一个场地、一条「已支付且在签到窗口内」的预约
        jdbc.update("INSERT INTO users(username, password_hash, role, status) VALUES (?, ?, 'USER', 'ACTIVE')",
                "d_smoke_user", "{noop}smoke");
        userId = jdbc.queryForObject("SELECT id FROM users WHERE username = 'd_smoke_user'", Long.class);

        jdbc.update("INSERT INTO venues(name, type, address, capacity, facilities, status) "
                        + "VALUES (?, ?, ?, ?, ?, 'AVAILABLE')",
                "冒烟测试自习室", "STUDY_ROOM", "测试楼 101", 20, "插座,台灯");
        venueId = jdbc.queryForObject("SELECT id FROM venues WHERE name = '冒烟测试自习室'", Long.class);

        jdbc.update("INSERT INTO venue_opening_rules(venue_id, day_of_week, start_time, end_time) "
                + "VALUES (?, 1, '08:00:00', '22:00:00')", venueId);

        LocalDateTime start = LocalDateTime.now().minusMinutes(10).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);
        jdbc.update("INSERT INTO reservations(user_id, venue_id, seat_id, start_time, end_time, amount, status, version) "
                        + "VALUES (?, ?, NULL, ?, ?, ?, 'PAID', 0)",
                userId, venueId, start, end, new BigDecimal("12.00"));
        reservationId = jdbc.queryForObject(
                "SELECT id FROM reservations WHERE user_id = ? ORDER BY id DESC LIMIT 1", Long.class, userId);

        jdbc.update("INSERT INTO orders(order_no, reservation_id, user_id, total_amount, status) "
                + "VALUES (?, ?, ?, ?, 'PAID')", "SMOKE" + reservationId, reservationId, userId, new BigDecimal("12.00"));

        CheckinQrVO qr = checkinService.generateToken(userId, reservationId, false);
        assertNotNull(qr.getQrImage(), "二维码图片应生成");
        assertNotNull(qr.getQrContent(), "二维码内容应是随机 token");
        assertFalse(qr.getQrContent().contains("reservationId"),
                "二维码不能包含预约 ID 字段");
        token = qr.getToken();

        String dbStatus = jdbc.queryForObject(
                "SELECT status FROM checkin_tokens WHERE token = ?", String.class, token);
        assertEquals("UNUSED", dbStatus, "新码在库里应为 UNUSED");
    }

    @Test
    @Order(2)
    void checkinOnceAndRejectReplay() {
        CheckinDTO dto = new CheckinDTO();
        dto.setToken(token);
        dto.setSource("QR");

        var vo = checkinService.checkin(userId, dto, false);
        assertTrue(vo.getSuccess(), "首次签到应成功");
        assertEquals("CHECKED_IN", vo.getStatus());

        // 库里 token 已核销
        assertEquals("USED", jdbc.queryForObject(
                "SELECT status FROM checkin_tokens WHERE token = ?", String.class, token));
        // 预约状态被条件更新
        assertEquals("CHECKED_IN", jdbc.queryForObject(
                "SELECT status FROM reservations WHERE id = ?", String.class, reservationId));
        // 记录落库，且只有一条
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM checkin_records WHERE reservation_id = ?", Integer.class, reservationId));

        // 重放同一二维码必须被拦
        BizException replay = assertThrows(BizException.class,
                () -> checkinService.checkin(userId, dto, false));
        assertTrue(replay.getMessage().contains("重复") || replay.getMessage().contains("已被使用"),
                "重放提示应说明已被使用，实际：" + replay.getMessage());
    }

    @Test
    @Order(3)
    void checkoutCompletesReservation() {
        CheckoutDTO dto = new CheckoutDTO();
        dto.setReservationId(reservationId);

        var vo = checkinService.checkout(userId, dto, false);
        assertTrue(vo.getSuccess());
        assertEquals("COMPLETED", vo.getStatus());
        assertTrue(vo.getStayMinutes() != null && vo.getStayMinutes() >= 0, "应回填在场时长");

        assertEquals("COMPLETED", jdbc.queryForObject(
                "SELECT status FROM reservations WHERE id = ?", String.class, reservationId));
        assertNotNull(jdbc.queryForObject(
                "SELECT checkout_time FROM checkin_records WHERE reservation_id = ?",
                LocalDateTime.class, reservationId), "签退时间应写入");

        // 重复签退被拦
        assertThrows(BizException.class, () -> checkinService.checkout(userId, dto, false));
    }

    @Test
    @Order(4)
    void reviewOnceAndRejectDuplicate() {
        ReviewDTO dto = new ReviewDTO();
        dto.setReservationId(reservationId);
        dto.setVenueId(venueId);
        dto.setRating(5);
        dto.setContent("冒烟测试：环境安静，插座够用");

        reviewService.submit(userId, dto);
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM venue_reviews WHERE reservation_id = ?", Integer.class, reservationId));

        // 同一预约再评一次必须被拦（业务预检 + 唯一约束）
        assertThrows(BizException.class, () -> reviewService.submit(userId, dto));

        ReviewSummaryVO summary = reviewService.summary(venueId);
        assertEquals(1L, summary.getReviewCount().longValue());
        assertEquals(0, new BigDecimal("5").compareTo(summary.getAverageRating()));
    }

    @Test
    @Order(5)
    void violationsAreIdempotentAndAppealWorks() {
        ViolationDTO dto = new ViolationDTO();
        dto.setUserId(userId);
        dto.setReservationId(reservationId);
        dto.setType("LATE");
        dto.setReason("冒烟测试：迟到 5 分钟");
        checkinService.recordViolation(dto);

        // 同预约同类型不能记两次
        assertThrows(BizException.class, () -> checkinService.recordViolation(dto));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM violation_records WHERE reservation_id = ? AND violation_type = 'LATE'",
                Integer.class, reservationId));

        Long violationId = jdbc.queryForObject(
                "SELECT id FROM violation_records WHERE reservation_id = ? AND violation_type = 'LATE'",
                Long.class, reservationId);

        // 申诉 → 运营通过 → 违规置 REVOKED
        AppealDTO appeal = new AppealDTO();
        appeal.setReason("冒烟测试：地铁故障导致迟到");
        checkinService.appeal(userId, violationId, appeal);
        assertEquals("PENDING", jdbc.queryForObject(
                "SELECT appeal_status FROM violation_records WHERE id = ?", String.class, violationId));

        HandleAppealDTO handle = new HandleAppealDTO();
        handle.setApproved(true);
        handle.setRemark("核实属实，撤销");
        checkinService.handleAppeal(999L, violationId, handle);
        assertEquals("REVOKED", jdbc.queryForObject(
                "SELECT status FROM violation_records WHERE id = ?", String.class, violationId));

        // 申诉通过后不出现在「生效」列表里
        ViolationQueryDTO query = new ViolationQueryDTO();
        query.setStatus("EFFECTIVE");
        PageVO<ViolationVO> page = checkinService.listViolations(userId, false, query);
        assertEquals(0, page.getTotal());
    }

    @Test
    @Order(6)
    void statsAggregateOnMySql() {
        LocalDate today = LocalDate.now();
        List<VenueUsageVO> usage = statsService.venueUsage(today, today);
        assertFalse(usage.isEmpty(), "使用率应有数据");
        VenueUsageVO row = usage.stream().filter(v -> v.getVenueId().equals(venueId)).findFirst().orElseThrow();
        assertTrue(row.getBookedMinutes().compareTo(BigDecimal.ZERO) > 0, "占用时长应大于 0");
        assertTrue(row.getUtilizationRate().compareTo(BigDecimal.ZERO) > 0, "使用率应大于 0");
        assertTrue(row.getOpenMinutesPerDay() == 840, "开放时段取 venue_opening_rules = 14 小时");

        List<DailyTrendVO> trend = statsService.dailyTrend(today, today);
        assertEquals(1, trend.size());

        List<HourlyHeatVO> heat = statsService.hourlyHeat(today, today);
        assertEquals(24, heat.size(), "按小时聚合应补满 24 桶");

        List<HotSlotVO> hot = statsService.hotSlots(today, today, 5);
        assertFalse(hot.isEmpty(), "热门时段应有数据");
    }

    @Test
    @Order(9)
    void cleanUp() {
        jdbc.update("DELETE FROM venue_reviews WHERE reservation_id = ?", reservationId);
        jdbc.update("DELETE FROM violation_records WHERE reservation_id = ?", reservationId);
        jdbc.update("DELETE FROM checkin_records WHERE reservation_id = ?", reservationId);
        jdbc.update("DELETE FROM checkin_tokens WHERE reservation_id = ?", reservationId);
        jdbc.update("DELETE FROM orders WHERE reservation_id = ?", reservationId);
        jdbc.update("DELETE FROM reservations WHERE id = ?", reservationId);
        jdbc.update("DELETE FROM venue_opening_rules WHERE venue_id = ?", venueId);
        jdbc.update("DELETE FROM venues WHERE id = ?", venueId);
        jdbc.update("DELETE FROM users WHERE id = ?", userId);
    }
}
