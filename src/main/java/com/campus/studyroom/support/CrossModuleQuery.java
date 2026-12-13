package com.campus.studyroom.support;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 跨模块只读网关（D同学新增）。
 * <p>
 * 签到 / 评价 / 统计三个模块需要读预约、场地、用户数据，但那些表归 B、C 同学负责，
 * 他们的 Mapper 还在 TODO 状态。为了做到「不改组员代码也能跑通」，
 * 这里用 JdbcTemplate 只做三件事：
 * <ul>
 *   <li>按 id / 日期读取预约快照（只读）</li>
 *   <li>在预约状态机允许的前提下做条件更新（PAID→CHECKED_IN、CHECKED_IN→COMPLETED）</li>
 *   <li>运营统计需要的聚合查询</li>
 * </ul>
 * 不新建、不修改任何属于组员的表结构，也不会写入别人的业务字段。
 */
@Component
@RequiredArgsConstructor
public class CrossModuleQuery {

    private static final String RESERVATION_COLUMNS =
            "id, reservation_no, user_id, venue_id, reservation_date, start_time, end_time, status, amount, create_time";

    private final JdbcTemplate jdbcTemplate;

    // ------------------------------------------------------------------ 预约

    /** 预约快照（只读视图，不代表 B 同学的实体） */
    public record ReservationSnapshot(Long id, String reservationNo, Long userId, Long venueId,
                                      LocalDate reservationDate, LocalTime startTime, LocalTime endTime,
                                      String status, BigDecimal amount) {

        public LocalDateTime startAt() {
            return LocalDateTime.of(reservationDate, startTime);
        }

        public LocalDateTime endAt() {
            return LocalDateTime.of(reservationDate, endTime);
        }

        public int plannedMinutes() {
            return (int) Duration.between(startAt(), endAt()).toMinutes();
        }
    }

    public Optional<ReservationSnapshot> findReservation(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            ReservationSnapshot snapshot = jdbcTemplate.queryForObject(
                    "SELECT " + RESERVATION_COLUMNS + " FROM reservations WHERE id = ?",
                    (rs, i) -> mapReservation(rs), id);
            return Optional.ofNullable(snapshot);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<ReservationSnapshot> findByReservationNo(String reservationNo) {
        try {
            ReservationSnapshot snapshot = jdbcTemplate.queryForObject(
                    "SELECT " + RESERVATION_COLUMNS + " FROM reservations WHERE reservation_no = ?",
                    (rs, i) -> mapReservation(rs), reservationNo);
            return Optional.ofNullable(snapshot);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<ReservationSnapshot> findReservations(LocalDate from, LocalDate to, Collection<String> statuses) {
        StringBuilder sql = new StringBuilder("SELECT r.id, r.reservation_no, r.user_id, r.venue_id, "
                + "r.reservation_date, r.start_time, r.end_time, r.status, r.amount, r.create_time "
                + "FROM reservations r WHERE r.reservation_date BETWEEN ? AND ?");
        List<Object> args = new ArrayList<>();
        args.add(from);
        args.add(to);
        appendStatusIn(sql, args, statuses);
        sql.append(" ORDER BY reservation_date, start_time");
        return jdbcTemplate.query(sql.toString(), (rs, i) -> mapReservation(rs), args.toArray());
    }

    /** 带前置状态的条件更新：只有状态符合预期才会改，返回影响行数 */
    public int updateReservationStatus(Long reservationId, String expectedStatus, String targetStatus) {
        return jdbcTemplate.update(
                "UPDATE reservations SET status = ?, update_time = CURRENT_TIMESTAMP "
                        + "WHERE id = ? AND status = ?",
                targetStatus, reservationId, expectedStatus);
    }

    private ReservationSnapshot mapReservation(ResultSet rs) throws SQLException {
        return new ReservationSnapshot(
                rs.getLong("id"),
                rs.getString("reservation_no"),
                rs.getLong("user_id"),
                rs.getLong("venue_id"),
                rs.getObject("reservation_date", LocalDate.class),
                rs.getObject("start_time", LocalTime.class),
                rs.getObject("end_time", LocalTime.class),
                rs.getString("status"),
                rs.getBigDecimal("amount"));
    }

    // ------------------------------------------------------------------ 场地

    public record VenueInfo(Long id, String name, LocalTime openTime, LocalTime closeTime, Integer status) {
    }

    public Optional<VenueInfo> findVenue(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            VenueInfo info = jdbcTemplate.queryForObject(
                    "SELECT id, name, open_time, close_time, status FROM venues WHERE id = ?",
                    (rs, i) -> new VenueInfo(
                            rs.getLong("id"),
                            rs.getString("name"),
                            rs.getObject("open_time", LocalTime.class),
                            rs.getObject("close_time", LocalTime.class),
                            (Integer) rs.getObject("status")),
                    id);
            return Optional.ofNullable(info);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public String findVenueName(Long id) {
        return findVenue(id).map(VenueInfo::name).orElse(null);
    }

    // ------------------------------------------------------------------ 用户

    public Long findUserIdByUsername(String username) {
        try {
            return jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = ?", Long.class, username);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    public String findUsername(Long userId) {
        return scalarString("SELECT username FROM users WHERE id = ?", userId);
    }

    public String findRealName(Long userId) {
        return scalarString("SELECT real_name FROM users WHERE id = ?", userId);
    }

    public String findUserRole(Long userId) {
        return scalarString("SELECT role FROM users WHERE id = ?", userId);
    }

    // ------------------------------------------------------------------ 概览统计

    public long countUsers() {
        return scalarLong("SELECT COUNT(*) FROM users");
    }

    public long countReservations() {
        return scalarLong("SELECT COUNT(*) FROM reservations");
    }

    public long countOrders() {
        return scalarLong("SELECT COUNT(*) FROM orders");
    }

    public long countVenues() {
        return scalarLong("SELECT COUNT(*) FROM venues");
    }

    public BigDecimal sumPaidAmount() {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM orders WHERE status = 'PAID'",
                BigDecimal.class);
        return value == null ? BigDecimal.ZERO : value;
    }

    // ---------------------------------------------- 运营分析：按场地 / 日期 / 小时

    /** 场地使用率行 */
    public record VenueUsageRow(Long venueId, String venueName, LocalTime openTime, LocalTime closeTime,
                                long reservationCount, BigDecimal bookedMinutes) {
    }

    private static final String BOOKED_MINUTES_EXPR =
            "(CAST(EXTRACT(HOUR FROM r.end_time) * 3600 + EXTRACT(MINUTE FROM r.end_time) * 60 AS DECIMAL(20,2))"
                    + " - CAST(EXTRACT(HOUR FROM r.start_time) * 3600 + EXTRACT(MINUTE FROM r.start_time) * 60 AS DECIMAL(20,2)))";

    public List<VenueUsageRow> venueUsage(LocalDate from, LocalDate to, Collection<String> statuses) {
        StringBuilder sql = new StringBuilder(
                "SELECT r.venue_id, v.name, v.open_time, v.close_time, COUNT(*) AS cnt, "
                        + "SUM(" + BOOKED_MINUTES_EXPR + ") / 60.0 AS booked_minutes "
                        + "FROM reservations r LEFT JOIN venues v ON v.id = r.venue_id "
                        + "WHERE r.reservation_date BETWEEN ? AND ?");
        List<Object> args = new ArrayList<>();
        args.add(from);
        args.add(to);
        appendStatusIn(sql, args, statuses);
        sql.append(" GROUP BY r.venue_id, v.name, v.open_time, v.close_time ORDER BY cnt DESC, r.venue_id");

        return jdbcTemplate.query(sql.toString(), (rs, i) -> new VenueUsageRow(
                rs.getLong("venue_id"),
                rs.getString("name"),
                rs.getObject("open_time", LocalTime.class),
                rs.getObject("close_time", LocalTime.class),
                rs.getLong("cnt"),
                rs.getBigDecimal("booked_minutes")), args.toArray());
    }

    /** 每日预约量 / 使用时长 */
    public record DailyRow(LocalDate day, long reservationCount, BigDecimal bookedMinutes) {
    }

    public List<DailyRow> dailyTrend(LocalDate from, LocalDate to, Collection<String> statuses) {
        StringBuilder sql = new StringBuilder(
                "SELECT r.reservation_date AS trend_date, COUNT(*) AS cnt, "
                        + "SUM(" + BOOKED_MINUTES_EXPR + ") / 60.0 AS booked_minutes "
                        + "FROM reservations r WHERE r.reservation_date BETWEEN ? AND ?");
        List<Object> args = new ArrayList<>();
        args.add(from);
        args.add(to);
        appendStatusIn(sql, args, statuses);
        sql.append(" GROUP BY r.reservation_date ORDER BY r.reservation_date");

        return jdbcTemplate.query(sql.toString(), (rs, i) -> new DailyRow(
                rs.getObject("trend_date", LocalDate.class),
                rs.getLong("cnt"),
                rs.getBigDecimal("booked_minutes")), args.toArray());
    }

    /** 按小时聚合：24 个桶，统计每个小时的预约笔数与实际占用分钟数 */
    public record HourlyRow(int hour, long reservationCount, BigDecimal bookedMinutes) {
    }

    private static final String HOURS_CTE =
            "WITH hours(h) AS (VALUES (0),(1),(2),(3),(4),(5),(6),(7),(8),(9),(10),(11),"
                    + "(12),(13),(14),(15),(16),(17),(18),(19),(20),(21),(22),(23))";

    public List<HourlyRow> hourlyHeat(LocalDate from, LocalDate to, Collection<String> statuses) {
        StringBuilder sql = new StringBuilder(HOURS_CTE + ", bookings AS ("
                + "SELECT CAST(EXTRACT(HOUR FROM r.start_time) * 3600 + EXTRACT(MINUTE FROM r.start_time) * 60 AS DECIMAL(20,2)) AS s, "
                + "CAST(EXTRACT(HOUR FROM r.end_time) * 3600 + EXTRACT(MINUTE FROM r.end_time) * 60 AS DECIMAL(20,2)) AS e "
                + "FROM reservations r WHERE r.reservation_date BETWEEN ? AND ?");
        List<Object> args = new ArrayList<>();
        args.add(from);
        args.add(to);
        appendStatusIn(sql, args, statuses);
        sql.append(") SELECT h.h AS hour_index, ")
                .append("SUM(CASE WHEN b.e > h.h * 3600 AND b.s < (h.h + 1) * 3600 THEN 1 ELSE 0 END) AS cnt, ")
                .append("SUM(CASE WHEN b.e > h.h * 3600 AND b.s < (h.h + 1) * 3600 THEN ")
                .append("(CASE WHEN b.e < (h.h + 1) * 3600 THEN b.e ELSE (h.h + 1) * 3600 END) ")
                .append("- (CASE WHEN b.s > h.h * 3600 THEN b.s ELSE h.h * 3600 END) ELSE 0 END) / 60.0 AS minutes ")
                .append("FROM hours h CROSS JOIN bookings b GROUP BY h.h ORDER BY h.h");

        return jdbcTemplate.query(sql.toString(), (rs, i) -> new HourlyRow(
                rs.getInt("hour_index"),
                rs.getLong("cnt"),
                rs.getBigDecimal("minutes")), args.toArray());
    }

    /** 热门时段：按开始时间分组 */
    public record HotSlotRow(LocalTime startTime, long reservationCount, BigDecimal bookedMinutes) {
    }

    public List<HotSlotRow> hotSlots(LocalDate from, LocalDate to, Collection<String> statuses, int limit) {
        StringBuilder sql = new StringBuilder(
                "SELECT r.start_time AS st, COUNT(*) AS cnt, "
                        + "SUM(" + BOOKED_MINUTES_EXPR + ") / 60.0 AS booked_minutes "
                        + "FROM reservations r WHERE r.reservation_date BETWEEN ? AND ?");
        List<Object> args = new ArrayList<>();
        args.add(from);
        args.add(to);
        appendStatusIn(sql, args, statuses);
        sql.append(" GROUP BY r.start_time ORDER BY cnt DESC, r.start_time LIMIT ?");
        args.add(limit);

        return jdbcTemplate.query(sql.toString(), (rs, i) -> new HotSlotRow(
                rs.getObject("st", LocalTime.class),
                rs.getLong("cnt"),
                rs.getBigDecimal("booked_minutes")), args.toArray());
    }

    // ------------------------------------------------------------------ 工具方法

    private void appendStatusIn(StringBuilder sql, List<Object> args, Collection<String> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return;
        }
        sql.append(" AND r.status IN (");
        int index = 0;
        for (String status : statuses) {
            sql.append(index++ == 0 ? "?" : ", ?");
            args.add(status);
        }
        sql.append(")");
    }

    private String scalarString(String sql, Object... args) {
        try {
            return jdbcTemplate.queryForObject(sql, String.class, args);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    private long scalarLong(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }
}
