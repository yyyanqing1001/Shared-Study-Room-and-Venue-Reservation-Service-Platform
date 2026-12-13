package com.campus.studyroom.checkin;

import com.campus.studyroom.AbstractModuleTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口层测试（D同学）：确认 URL 映射、请求头识别当前用户、JSON 返回结构。
 * <p>
 * 关掉安全过滤器（A 同学的 JWT 尚未接入），当前用户通过 X-User-Id 传入 ——
 * 这也是前端联调阶段的兜底通道。
 */
@AutoConfigureMockMvc(addFilters = false)
class CheckinApiTest extends AbstractModuleTest {

    @Autowired
    private MockMvc mockMvc;

    private String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("POST /api/checkin/token 返回二维码 data URL，且内容不是预约 ID")
    void generateTokenEndpoint() throws Exception {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");

        String json = body(mockMvc.perform(post("/api/checkin/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", String.valueOf(USER_A))
                        .content("{\"reservationId\":" + rid + "}"))
                .andExpect(status().isOk())
                .andReturn());

        assertThat(json).contains("\"code\":200");
        assertThat(json).contains("data:image/png;base64,");
        assertThat(json).contains("\"qrContent\"");
        assertThat(json).doesNotContain("\"qrContent\":\"" + rid + "\"");
    }

    @Test
    @DisplayName("POST /api/checkin 签到成功，重复提交返回 409 业务码")
    void checkinEndpointAndReplay() throws Exception {
        long rid = todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "PAID");
        String generated = body(mockMvc.perform(post("/api/checkin/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", String.valueOf(USER_A))
                        .content("{\"reservationId\":" + rid + "}"))
                .andReturn());
        String token = generated.split("\"token\":\"")[1].split("\"")[0];

        String first = body(mockMvc.perform(post("/api/checkin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", String.valueOf(USER_A))
                        .content("{\"token\":\"" + token + "\",\"source\":\"QR\"}"))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(first).contains("\"success\":true");

        String second = body(mockMvc.perform(post("/api/checkin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", String.valueOf(USER_A))
                        .content("{\"token\":\"" + token + "\",\"source\":\"QR\"}"))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(second).contains("\"code\":409");
        assertThat(second).contains("已被使用");
    }

    @Test
    @DisplayName("GET /api/checkin/violations 返回分页结构")
    void violationEndpoint() throws Exception {
        String json = body(mockMvc.perform(get("/api/checkin/violations")
                        .header("X-User-Id", String.valueOf(USER_A)))
                .andExpect(status().isOk())
                .andReturn());

        assertThat(json).contains("\"total\":0");
        assertThat(json).contains("\"list\":[]");
    }

    @Test
    @DisplayName("GET /api/stats/dashboard 返回 24 个小时桶")
    void statsEndpoint() throws Exception {
        todayReservation(USER_A, VENUE_1, LocalTime.of(10, 0), LocalTime.of(12, 0), "COMPLETED");

        String json = body(mockMvc.perform(get("/api/stats/dashboard")
                        .header("X-User-Id", String.valueOf(STAFF)))
                .andExpect(status().isOk())
                .andReturn());

        assertThat(json).contains("\"hourlyHeat\"");
        assertThat(json).contains("\"venueUsage\"");
        assertThat(json).contains("\"hotSlots\"");
        assertThat(json).contains("\"label\":\"10:00\"");
    }
}
