package com.campus.studyroom;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * D 模块集成测试基类：H2 内存库 + 固定时钟。
 * <p>
 * 固定时钟让「提前签到 / 迟到 / 超时 / 爽约」这些时间相关规则可复现，
 * 不用 sleep，也不用真的等到晚上。
 */
@SpringBootTest
@Import(AbstractModuleTest.FixedClockConfig.class)
public abstract class AbstractModuleTest {

    /** 所有用例统一把「现在」固定在这一刻 */
    protected static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 13, 10, 0, 0);

    protected static final long USER_A = 1L;
    protected static final long USER_B = 2L;
    protected static final long STAFF = 9L;
    protected static final long VENUE_1 = 101L;
    protected static final long VENUE_2 = 102L;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected DataSource dataSource;

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        }
    }

    @BeforeEach
    void resetSchema() {
        executeScript("db/schema-h2.sql");
        seedUsers();
        seedVenues();
    }

    private void executeScript(String classpath) {
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource(classpath));
        } catch (SQLException e) {
            throw new IllegalStateException("执行测试建表脚本失败: " + classpath, e);
        }
    }

    private void seedUsers() {
        jdbc.update("INSERT INTO users (id, username, password_hash, role, status) VALUES (?,?,?,?,?)",
                USER_A, "zhangsan", "{noop}x", "USER", "ACTIVE");
        jdbc.update("INSERT INTO users (id, username, password_hash, role, status) VALUES (?,?,?,?,?)",
                USER_B, "lisi", "{noop}x", "USER", "ACTIVE");
        jdbc.update("INSERT INTO users (id, username, password_hash, role, status) VALUES (?,?,?,?,?)",
                STAFF, "operator", "{noop}x", "OPERATOR", "ACTIVE");
    }

    private void seedVenues() {
        // venues 表没有 open_time / close_time，开放时段在 venue_opening_rules；
        // 也没有 base_price，价格在 venue_price_rules。
        jdbc.update("INSERT INTO venues (id, name, type, address, capacity, facilities, status) "
                        + "VALUES (?,?,?,?,?,?,?)",
                VENUE_1, "静园自习室 A101", "STUDY_ROOM", "图书馆 1 层", 40, "静音空调、插座", "AVAILABLE");
        jdbc.update("INSERT INTO venues (id, name, type, address, capacity, facilities, status) "
                        + "VALUES (?,?,?,?,?,?,?)",
                VENUE_2, "研讨室 B203", "SEMINAR_ROOM", "教学楼 B 座", 10, "投影、白板", "AVAILABLE");
        for (int day = 1; day <= 7; day++) {
            jdbc.update("INSERT INTO venue_opening_rules (venue_id, day_of_week, start_time, end_time) "
                    + "VALUES (?,?,?,?)", VENUE_1, day, LocalTime.of(8, 0), LocalTime.of(22, 0));
            jdbc.update("INSERT INTO venue_opening_rules (venue_id, day_of_week, start_time, end_time) "
                    + "VALUES (?,?,?,?)", VENUE_2, day, LocalTime.of(9, 0), LocalTime.of(21, 0));
        }
        jdbc.update("INSERT INTO venue_price_rules (venue_id, start_time, end_time, user_type, price) "
                + "VALUES (?,?,?,?,?)", VENUE_1, LocalTime.of(8, 0), LocalTime.of(22, 0), "ALL",
                new java.math.BigDecimal("10.00"));
        jdbc.update("INSERT INTO venue_price_rules (venue_id, start_time, end_time, user_type, price) "
                + "VALUES (?,?,?,?,?)", VENUE_2, LocalTime.of(9, 0), LocalTime.of(21, 0), "ALL",
                new java.math.BigDecimal("20.00"));
    }

    // ---------------------------------------------------------------- 造数据

    protected long nextReservationId = 1000L;

    /** 造一条预约：reservations 只有 start_time / end_time（datetime） */
    protected long reservation(long userId, long venueId, LocalDate date,
                               LocalTime start, LocalTime end, String status) {
        long id = nextReservationId++;
        jdbc.update("INSERT INTO reservations (id, user_id, venue_id, start_time, end_time, "
                        + "amount, status, version, created_at, updated_at) VALUES (?,?,?,?,?,?,?,?,?,?)",
                id, userId, venueId, LocalDateTime.of(date, start), LocalDateTime.of(date, end),
                new java.math.BigDecimal("20.00"), status, 0, NOW, NOW);
        return id;
    }

    protected long todayReservation(long userId, long venueId, LocalTime start, LocalTime end, String status) {
        return reservation(userId, venueId, NOW.toLocalDate(), start, end, status);
    }

    protected String reservationStatus(long reservationId) {
        return jdbc.queryForObject("SELECT status FROM reservations WHERE id = ?", String.class, reservationId);
    }

    protected int countRows(String table, String whereClause, Object... args) {
        Integer value = jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE " + whereClause,
                Integer.class, args);
        return value == null ? 0 : value;
    }

    protected Instant toInstant(LocalDateTime time) {
        return time.atZone(ZoneId.systemDefault()).toInstant();
    }
}
