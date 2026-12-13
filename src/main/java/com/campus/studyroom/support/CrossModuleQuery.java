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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 跨模块只读网关（D同学）。
 * <p>
 * 对应小组统一建的 MySQL 库（stdyroom）。这里不碰组员的 Service，只用 JdbcTemplate 做三件事：
 * <ul>
 *   <li>读预约快照（reservations.start_time / end_time 都是 datetime，没有 reservation_date 列，
 *       日期由 start_time 派生）</li>
 *   <li>在状态机允许时做条件更新（PAID→CHECKED_IN、CHECKED_IN→COMPLETED），写的是 updated_at</li>
 *   <li>运营统计需要的聚合（使用率、每日趋势、24 小时热力、热门时段），全部 MySQL 方言</li>
 * </ul>
 * 只读写属于本模块的语义，不改组员的表结构（申诉/回复列见 docs/db/d_add_appeal_reply.sql）。
 */
@Component
@RequiredArgsConstructor
public class CrossModuleQuery {

    /** 实际表列名：没有 reservation_no / reservation_date / create_time */
    private static final String RESERVATION_COLUMNS =
            "id, user_id, venue_id, start_time, end_time, status, amount, created_at";

    /** 没有排期规则时的兜底开放时段 */
    private static final LocalTime DEFAULT_OPEN = LocalTime.of(8, 0);
    private static final LocalTime DEFAULT_CLOSE = LocalTime.of(22, 0);

    private final JdbcTemplate jdbcTemplate;

    // ------------------------------------------------------------------ 预约

    /**
     * 预约快照（只读视图）。
     * 表里只有一个 datetime 区间，这里拆成「日期 + 起止时刻」，
     * 上层（签到核验、评价、统计）不用关心存储形态。
     */
    public record ReservationSnapshot(Long id, String reservationNo, Long userId, Long venueId,
                                      LocalDate reservationDate, LocalTime startTime, LocalTime endTime,
                                      String status, BigDecimal amount) {

        public LocalDateTime startAt() {
            return LocalDateTime.of(reservationDate, startTime);
        }

        /** 跨零点预约（end_time 早于 start_time）按次日处理 */
        public LocalDateTime endAt() {
            LocalDateTime end = LocalDateTime.of(reservationDate, endTime);
            return end.isBefore(startAt()) ? end.plusDays(1) : end;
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

    /**
     * 表里没有 reservation_no 列，前端展示的预约号统一由 id 派生（R000001）。
     * 这里同时兼容「R000001」和纯数字两种入参。
     */
    public Optional<ReservationSnapshot> findByReservationNo(String reservationNo) {
        if (reservationNo == null || reservationNo.isBlank()) {
            return Optional.empty();
        }
        String digits = reservationNo.trim().replaceAll("^[Rr]", "");
        try {
            return findReservation(Long.parseLong(digits));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public List<ReservationSnapshot> findReservations(LocalDate from, LocalDate to, Collection<String> statuses) {
        StringBuilder sql = new StringBuilder("SELECT " + RESERVATION_COLUMNS
                + " FROM reservations r WHERE CAST(r.start_time AS DATE) BETWEEN ? AND ?");
        List<Object> args = new ArrayList<>();
        args.add(from);
        args.add(to);
        appendStatusIn(sql, args, statuses);
        sql.append(" ORDER BY r.start_time");
        return jdbcTemplate.query(sql.toString(), (rs, i) -> mapReservation(rs), args.toArray());
    }

    /** 带前置状态的条件更新：只有状态符合预期才会改，返回影响行数 */
    public int updateReservationStatus(Long reservationId, String expectedStatus, String targetStatus) {
        return jdbcTemplate.update(
                "UPDATE reservations SET status = ?, updated_at = CURRENT_TIMESTAMP "
                        + "WHERE id = ? AND status = ?",
                targetStatus, reservationId, expectedStatus);
    }

    private ReservationSnapshot mapReservation(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        LocalDateTime start = rs.getObject("start_time", LocalDateTime.class);
        LocalDateTime end = rs.getObject("end_time", LocalDateTime.class);
        return new ReservationSnapshot(
                id,
                String.format("R%06d", id),
                rs.getLong("user_id"),
                rs.getLong("venue_id"),
                start == null ? null : start.toLocalDate(),
                start == null ? null : start.toLocalTime(),
                end == null ? null : end.toLocalTime(),
                rs.getString("status"),
                rs.getBigDecimal("amount"));
    }

    // ------------------------------------------------------------------ 场地

    /** status 在统一表里是字符串（AVAILABLE 等），不是 0/1 */
    public record VenueInfo(Long id, String name, LocalTime openTime, LocalTime closeTime, String status) {
    }

    public Optional<VenueInfo> findVenue(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            VenueInfo info = jdbcTemplate.queryForObject(
                    "SELECT v.id, v.name, v.status, "
                            + "(SELECT MIN(o.start_time) FROM venue_opening_rules o WHERE o.venue_id = v.id) AS open_time, "
                            + "(SELECT MAX(o.end_time) FROM venue_opening_rules o WHERE o.venue_id = v.id) AS close_time "
                            + "FROM venues v WHERE v.id = ?",
                    (rs, i) -> {
                        java.sql.Time open = rs.getTime("open_time");
                        java.sql.Time close = rs.getTime("close_time");
                        return new VenueInfo(
                                rs.getLong("id"),
                                rs.getString("name"),
                                open == null ? DEFAULT_OPEN : open.toLocalTime(),
                                close == null ? DEFAULT_CLOSE : close.toLocalTime(),
                                rs.getString("status"));
                    },
                    id);
            return Optional.ofNullable(info);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public String findVenueName(Long id) {
        return findVenue(id).map(VenueInfo::name).orElse(null);
    }

    /** 一次取全部场地的开放时段，避免按场地循环查库 */
    private Map<Long, LocalTime[]> openingRules() {
        Map<Long, LocalTime[]> map = new HashMap<>();
        jdbcTemplate.query("SELECT venue_id, MIN(start_time) AS o, MAX(end_time) AS c "
                + "FROM venue_opening_rules GROUP BY venue_id", rs -> {
            java.sql.Time open = rs.getTime("o");
            java.sql.Time close = rs.getTime("c");
            if (open != null && close != null) {
                map.put(rs.getLong("venue_id"), new LocalTime[]{open.toLocalTime(), close.toLocalTime()});
            }
        });
        return map;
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

    /** 统一表没有 real_name 列，姓名统一回落用户名 */
    public String findRealName(Long userId) {
        return findUsername(userId);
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

    /** 订单金额列是 total_amount；已支付/已完成的都算收入 */
    public BigDecimal sumPaidAmount() {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_amount), 0) FROM orders "
                        + "WHERE status IN ('PAID', 'COMPLETED', 'SUCCESS')",
                BigDecimal.class);
        return value == null ? BigDecimal.ZERO : value;
    }

    // ---------------------------------------------- 运营分析：按场地 / 日期 / 小时
    //
    // 聚合逻辑放在 Java 里而不是 SQL 里，原因有两点：
    // 1) 生产库是 MySQL、测试库是 H2，两边的日期/时长函数不通用（TIMESTAMPDIFF、TIME() 等）；
    // 2) 课程项目数据量小，按行取回再聚合更可读，也不用为换库改 SQL。

    /** 场地使用率行 */
    public record VenueUsageRow(Long venueId, String venueName, LocalTime openTime, LocalTime closeTime,
                                long reservationCount, BigDecimal bookedMinutes) {
    }

    public List<VenueUsageRow> venueUsage(LocalDate from, LocalDate to, Collection<String> statuses) {
        String sql = "SELECT r.venue_id AS venue_id, v.name AS name, r.start_time AS st, r.end_time AS en "
                + "FROM reservations r LEFT JOIN venues v ON v.id = r.venue_id "
                + "WHERE CAST(r.start_time AS DATE) BETWEEN ? AND ?" + statusClause(statuses)
                + " ORDER BY r.start_time";
        Object[] args = rangeArgs(from, to, statuses);

        Map<Long, long[]> counts = new LinkedHashMap<>();
        Map<Long, String> names = new HashMap<>();
        Map<Long, BigDecimal> minutes = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            Long venueId = rs.getLong("venue_id");
            counts.computeIfAbsent(venueId, key -> new long[1])[0]++;
            names.putIfAbsent(venueId, rs.getString("name"));
            minutes.merge(venueId,
                    BigDecimal.valueOf(minutesBetween(
                            rs.getObject("st", LocalDateTime.class),
                            rs.getObject("en", LocalDateTime.class))),
                    BigDecimal::add);
        }, args);

        Map<Long, LocalTime[]> rules = openingRules();
        List<VenueUsageRow> rows = new ArrayList<>();
        counts.forEach((venueId, counter) -> {
            LocalTime[] open = rules.getOrDefault(venueId, new LocalTime[]{DEFAULT_OPEN, DEFAULT_CLOSE});
            rows.add(new VenueUsageRow(venueId, names.get(venueId), open[0], open[1],
                    counter[0], minutes.getOrDefault(venueId, BigDecimal.ZERO)));
        });
        rows.sort((a, b) -> {
            int byCount = Long.compare(b.reservationCount(), a.reservationCount());
            return byCount != 0 ? byCount : Long.compare(a.venueId(), b.venueId());
        });
        return rows;
    }

    /** 每日预约量 / 使用时长（分钟） */
    public record DailyRow(LocalDate day, long reservationCount, BigDecimal bookedMinutes) {
    }

    public List<DailyRow> dailyTrend(LocalDate from, LocalDate to, Collection<String> statuses) {
        String sql = "SELECT CAST(r.start_time AS DATE) AS trend_date, "
                + "r.start_time AS st, r.end_time AS en "
                + "FROM reservations r WHERE CAST(r.start_time AS DATE) BETWEEN ? AND ?"
                + statusClause(statuses) + " ORDER BY trend_date";
        Object[] args = rangeArgs(from, to, statuses);

        Map<LocalDate, long[]> counts = new LinkedHashMap<>();
        Map<LocalDate, BigDecimal> minutes = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            LocalDate day = rs.getObject("trend_date", LocalDate.class);
            if (day == null) {
                return;
            }
            counts.computeIfAbsent(day, key -> new long[1])[0]++;
            minutes.merge(day,
                    BigDecimal.valueOf(minutesBetween(
                            rs.getObject("st", LocalDateTime.class),
                            rs.getObject("en", LocalDateTime.class))),
                    BigDecimal::add);
        }, args);

        List<DailyRow> rows = new ArrayList<>(counts.size());
        counts.forEach((day, counter) -> rows.add(new DailyRow(day, counter[0],
                minutes.getOrDefault(day, BigDecimal.ZERO))));
        rows.sort((a, b) -> a.day().compareTo(b.day()));
        return rows;
    }

    /** 按小时聚合：24 个桶，统计每个小时的预约笔数与实际占用分钟数 */
    public record HourlyRow(int hour, long reservationCount, BigDecimal bookedMinutes) {
    }

    public List<HourlyRow> hourlyHeat(LocalDate from, LocalDate to, Collection<String> statuses) {
        String sql = "SELECT r.start_time AS st, r.end_time AS en FROM reservations r "
                + "WHERE CAST(r.start_time AS DATE) BETWEEN ? AND ?" + statusClause(statuses);
        Object[] args = rangeArgs(from, to, statuses);

        long[] counts = new long[24];
        BigDecimal[] minutes = new BigDecimal[24];
        for (int i = 0; i < 24; i++) {
            minutes[i] = BigDecimal.ZERO;
        }

        jdbcTemplate.query(sql, rs -> {
            LocalDateTime start = rs.getObject("st", LocalDateTime.class);
            LocalDateTime end = rs.getObject("en", LocalDateTime.class);
            if (start == null || end == null) {
                return;
            }
            long startSec = start.toLocalTime().toSecondOfDay();
            long endSec = end.toLocalTime().toSecondOfDay();
            if (endSec <= startSec) {
                // 跨零点：结束时刻算到次日
                endSec += 86400;
            }
            for (int hour = 0; hour < 24; hour++) {
                long bucketStart = hour * 3600L;
                long bucketEnd = bucketStart + 3600L;
                long overlap = Math.min(endSec, bucketEnd) - Math.max(startSec, bucketStart);
                if (overlap > 0) {
                    counts[hour]++;
                    minutes[hour] = minutes[hour].add(BigDecimal.valueOf(overlap / 60));
                }
            }
        }, args);

        List<HourlyRow> rows = new ArrayList<>(24);
        for (int hour = 0; hour < 24; hour++) {
            rows.add(new HourlyRow(hour, counts[hour], minutes[hour]));
        }
        return rows;
    }

    /** 热门时段：按开始时刻分组 */
    public record HotSlotRow(LocalTime startTime, long reservationCount, BigDecimal bookedMinutes) {
    }

    public List<HotSlotRow> hotSlots(LocalDate from, LocalDate to, Collection<String> statuses, int limit) {
        String sql = "SELECT r.start_time AS st, r.end_time AS en FROM reservations r "
                + "WHERE CAST(r.start_time AS DATE) BETWEEN ? AND ?" + statusClause(statuses);
        Object[] args = rangeArgs(from, to, statuses);

        Map<LocalTime, long[]> counts = new LinkedHashMap<>();
        Map<LocalTime, BigDecimal> minutes = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            LocalDateTime start = rs.getObject("st", LocalDateTime.class);
            LocalDateTime end = rs.getObject("en", LocalDateTime.class);
            if (start == null) {
                return;
            }
            LocalTime slot = start.toLocalTime();
            counts.computeIfAbsent(slot, key -> new long[1])[0]++;
            minutes.merge(slot, BigDecimal.valueOf(minutesBetween(start, end)), BigDecimal::add);
        }, args);

        List<HotSlotRow> rows = new ArrayList<>(counts.size());
        counts.forEach((slot, counter) -> rows.add(new HotSlotRow(slot, counter[0],
                minutes.getOrDefault(slot, BigDecimal.ZERO))));
        rows.sort((a, b) -> {
            int byCount = Long.compare(b.reservationCount(), a.reservationCount());
            return byCount != 0 ? byCount : a.startTime().compareTo(b.startTime());
        });
        int size = Math.max(1, Math.min(limit, rows.size()));
        return new ArrayList<>(rows.subList(0, size));
    }

    private long minutesBetween(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return 0L;
        }
        return Math.max(Duration.between(start, end).toMinutes(), 0L);
    }

    /** 占位符拼接：状态过滤的 ? 个数与 rangeArgs 保持一致 */
    private String statusClause(Collection<String> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return "";
        }
        StringBuilder clause = new StringBuilder(" AND r.status IN (");
        for (int i = 0; i < statuses.size(); i++) {
            clause.append(i == 0 ? "?" : ", ?");
        }
        return clause.append(")").toString();
    }

    private Object[] rangeArgs(LocalDate from, LocalDate to, Collection<String> statuses) {
        List<Object> args = new ArrayList<>();
        args.add(from);
        args.add(to);
        if (statuses != null) {
            args.addAll(statuses);
        }
        return args.toArray();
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
