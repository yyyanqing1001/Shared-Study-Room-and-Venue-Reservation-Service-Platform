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
    }

    private void seedVenues() {
    }

    // ---------------------------------------------------------------- 造数据

    protected long nextReservationId = 1000L;

    protected long reservation(long userId, long venueId, LocalDate date,
                               LocalTime start, LocalTime end, String status) {
        long id = nextReservationId++;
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
