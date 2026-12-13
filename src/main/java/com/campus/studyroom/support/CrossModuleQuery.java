package com.campus.studyroom.support;

import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * 跨模块只读查询。
 * <p>
 * 只 SELECT 其它模块的「真实业务表」，不修改 B/C 同学的实体和 Mapper；
 * 签到、评价、统计模块通过这里拿预约快照和聚合数据。
 */
@Repository
public class CrossModuleQuery {

    private final JdbcTemplate jdbc;

    public CrossModuleQuery(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ============================================================ 预约快照

    public record ReservationSnapshot(Long id, Long userId, Long venueId, String reservationNo,
                                      LocalDate reservationDate, LocalTime startTime, LocalTime endTime,
                                      String status, BigDecimal amount) {

        public LocalDateTime startAt() {
            return reservationDate == null || startTime == null ? null : LocalDateTime.of(reservationDate, startTime);
        }

        public LocalDateTime endAt() {
            return reservationDate == null || endTime == null ? null : LocalDateTime.of(reservationDate, endTime);
        }

        public int plannedMinutes() {
            LocalDateTime a = startAt();
            LocalDateTime b = endAt();
            return a == null || b == null ? 0 : (int) Math.max(Duration.between(a, b).toMinutes(), 0);
        }
    }

    private static final RowMapper<ReservationSnapshot> RESERVATION_MAPPER = (rs, n) -> new ReservationSnapshot(
            rs.getLong("id"), rs.getLong("user_id"), rs.getLong("venue_id"),
            rs.getString("reservation_no"),
            rs.getDate("reservation_date") == null ? null : rs.getDate("reservation_date").toLocalDate(),
            rs.getTime("start_time") == null ? null : rs.getTime("start_time").toLocalTime(),
            rs.getTime("end_time") == null ? null : rs.getTime("end_time").toLocalTime(),
            rs.getString("status"), rs.getBigDecimal("amount"));

    private static final String RESERVATION_COLUMNS =
            "id, user_id, venue_id, reservation_no, reservation_date, start_time, end_time, status, amount";

    public Optional<ReservationSnapshot> findReservation(Long reservationId) {
        List<ReservationSnapshot> list = jdbc.query(
                "SELECT " + RESERVATION_COLUMNS + " FROM reservations WHERE id = ?",
                RESERVATION_MAPPER, reservationId);
        return list.stream().findFirst();
    }

    public List<ReservationSnapshot> findReservations(LocalDate from, LocalDate to, List<String> statuses) {
        String sql = "SELECT " + RESERVATION_COLUMNS + " FROM reservations "
                + "WHERE reservation_date BETWEEN ? AND ? AND status IN (" + placeholders(statuses) + ")";
        List<Object> args = new ArrayList<>();
        args.add(java.sql.Date.valueOf(from));
        args.add(java.sql.Date.valueOf(to));
        args.addAll(statuses);
        return jdbc.query(sql, RESERVATION_MAPPER, args.toArray());
    }

    public int updateReservationStatus(Long reservationId, String fromStatus, String toStatus) {
        return jdbc.update("UPDATE reservations SET status = ? WHERE id = ? AND status = ?",
                toStatus, reservationId, fromStatus);
    }

    public String findVenueName(Long venueId) {
        return jdbc.query("SELECT name FROM venues WHERE id = ?",
                rs -> rs.next() ? rs.getString(1) : null, venueId);
    }

    public String findUsername(Long userId) {
        return jdbc.query("SELECT username FROM users WHERE id = ?",
                rs -> rs.next() ? rs.getString(1) : null, userId);
    }

    // ============================================================ 统计行

    public record VenueUsageRow(Long venueId, String venueName, LocalTime openTime, LocalTime closeTime,
                                Long reservationCount, BigDecimal bookedMinutes) {
    }

    public record DailyRow(LocalDate day, Long reservationCount, BigDecimal bookedMinutes) {
    }

    public record HourlyRow(Integer hour, Long reservationCount, BigDecimal bookedMinutes) {
    }

    public record HotSlotRow(LocalTime startTime, Long reservationCount, BigDecimal bookedMinutes) {
    }

    public List<VenueUsageRow> venueUsage(LocalDate from, LocalDate to, List<String> statuses) {
        String sql = "SELECT v.id AS venueId, v.name AS venueName, v.open_time AS openTime, "
                + "v.close_time AS closeTime, COUNT(r.id) AS reservationCount, "
                + "COALESCE(SUM(TIMESTAMPDIFF(MINUTE, r.start_time, r.end_time)), 0) AS bookedMinutes "
                + "FROM venues v LEFT JOIN reservations r ON r.venue_id = v.id "
                + "AND r.status IN (" + placeholders(statuses) + ") "
                + "AND r.reservation_date BETWEEN ? AND ? "
                + "GROUP BY v.id, v.name, v.open_time, v.close_time";
        List<Object> args = new ArrayList<>(statuses);
        args.add(java.sql.Date.valueOf(from));
        args.add(java.sql.Date.valueOf(to));
        return jdbc.query(sql, (rs, n) -> new VenueUsageRow(
                rs.getLong("venueId"), rs.getString("venueName"),
                toTime(rs, "openTime"), toTime(rs, "closeTime"),
                rs.getLong("reservationCount"), rs.getBigDecimal("bookedMinutes")), args.toArray());
    }

    public List<DailyRow> dailyTrend(LocalDate from, LocalDate to, List<String> statuses) {
        String sql = "SELECT reservation_date AS day, COUNT(*) AS reservationCount, "
                + "COALESCE(SUM(TIMESTAMPDIFF(MINUTE, start_time, end_time)), 0) AS bookedMinutes "
                + "FROM reservations WHERE reservation_date BETWEEN ? AND ? "
                + "AND status IN (" + placeholders(statuses) + ") GROUP BY reservation_date";
        List<Object> args = new ArrayList<>();
        args.add(java.sql.Date.valueOf(from));
        args.add(java.sql.Date.valueOf(to));
        args.addAll(statuses);
        return jdbc.query(sql, (rs, n) -> new DailyRow(
                rs.getDate("day").toLocalDate(), rs.getLong("reservationCount"),
                rs.getBigDecimal("bookedMinutes")), args.toArray());
    }

    public List<HourlyRow> hourlyHeat(LocalDate from, LocalDate to, List<String> statuses) {
        String sql = "SELECT HOUR(start_time) AS hour, COUNT(*) AS reservationCount, "
                + "COALESCE(SUM(TIMESTAMPDIFF(MINUTE, start_time, end_time)), 0) AS bookedMinutes "
                + "FROM reservations WHERE reservation_date BETWEEN ? AND ? "
                + "AND status IN (" + placeholders(statuses) + ") GROUP BY HOUR(start_time)";
        List<Object> args = new ArrayList<>();
        args.add(java.sql.Date.valueOf(from));
        args.add(java.sql.Date.valueOf(to));
        args.addAll(statuses);
        return jdbc.query(sql, (rs, n) -> new HourlyRow(
                rs.getInt("hour"), rs.getLong("reservationCount"),
                rs.getBigDecimal("bookedMinutes")), args.toArray());
    }

    public List<HotSlotRow> hotSlots(LocalDate from, LocalDate to, List<String> statuses, int limit) {
        String sql = "SELECT start_time AS startTime, COUNT(*) AS reservationCount, "
                + "COALESCE(SUM(TIMESTAMPDIFF(MINUTE, start_time, end_time)), 0) AS bookedMinutes "
                + "FROM reservations WHERE reservation_date BETWEEN ? AND ? "
                + "AND status IN (" + placeholders(statuses) + ") "
                + "GROUP BY start_time ORDER BY reservationCount DESC LIMIT ?";
        List<Object> args = new ArrayList<>();
        args.add(java.sql.Date.valueOf(from));
        args.add(java.sql.Date.valueOf(to));
        args.addAll(statuses);
        args.add(limit);
        return jdbc.query(sql, (rs, n) -> new HotSlotRow(
                toTime(rs, "startTime"), rs.getLong("reservationCount"),
                rs.getBigDecimal("bookedMinutes")), args.toArray());
    }

    // ============================================================ 概览计数

    public long countUsers() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
    }

    public long countReservations() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM reservations", Long.class);
    }

    public long countOrders() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM orders", Long.class);
    }

    public long countVenues() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM venues", Long.class);
    }

    public BigDecimal sumPaidAmount() {
        BigDecimal value = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM orders WHERE status = 'PAID'", BigDecimal.class);
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String placeholders(List<String> values) {
        return String.join(",", Collections.nCopies(values.size(), "?"));
    }

    private static LocalTime toTime(java.sql.ResultSet rs, String column) throws java.sql.SQLException {
        java.sql.Time time = rs.getTime(column);
        return time == null ? null : time.toLocalTime();
    }
}
