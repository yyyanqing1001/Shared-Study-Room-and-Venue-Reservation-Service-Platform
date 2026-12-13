package com.campus.studyroom.tool;

import com.campus.studyroom.agent.support.AgentContext;
import com.campus.studyroom.common.enums.ReservationStatus;
import com.campus.studyroom.order.dto.OrderVO;
import com.campus.studyroom.order.service.OrderService;
import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.dto.ReservationVO;
import com.campus.studyroom.reservation.service.ReservationService;
import com.campus.studyroom.venue.dto.CalendarVO;
import com.campus.studyroom.venue.dto.TimeSlotVO;
import com.campus.studyroom.venue.entity.Venue;
import com.campus.studyroom.venue.service.PriceService;
import com.campus.studyroom.venue.service.VenueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AI 可调用工具（C同学负责）。
 *
 * 每个 @Tool 方法由模型按需调用；当前用户 id 由 AgentContext（ThreadLocal）传入，
 * 工具内部一律走真实业务服务，不编造数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomTools {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final VenueService venueService;
    private final PriceService priceService;
    private final ReservationService reservationService;
    private final OrderService orderService;

    @Tool(description = "列出所有可预约场地（名称、类型、位置、可容纳人数、每小时参考价）")
    public String listVenues() {
        List<Venue> venues = venueService.list(null);
        if (venues.isEmpty()) {
            return "当前没有可预约的场地。";
        }
        String text = venues.stream()
                .limit(20)
                .map(v -> String.format("场地ID=%d，%s（%s，%s，可容纳 %s 人，参考价 %s 元/小时）",
                        v.getId(), v.getName(), v.getType(), v.getLocation(),
                        v.getCapacity(), v.getBasePrice()))
                .collect(Collectors.joining("；"));
        AgentContext.record("listVenues", "{}", text);
        return text;
    }

    @Tool(description = "查询某个场地某天的可预约时段，返回可用时段与对应价格")
    public String queryAvailableSlots(
            @ToolParam(description = "场地 id") Long venueId,
            @ToolParam(description = "日期，格式 yyyy-MM-dd") String date) {
        CalendarVO calendar = venueService.getCalendar(venueId, date);
        List<TimeSlotVO> slots = calendar.getSlots();
        String available = slots.stream()
                .filter(s -> Boolean.TRUE.equals(s.getAvailable()))
                .map(this::slotText)
                .collect(Collectors.joining("、"));
        String result = available.isEmpty()
                ? String.format("%s 当天已无可用时段。", date)
                : String.format("%s 可用时段：%s", date, available);
        AgentContext.record("queryAvailableSlots",
                String.format("{\"venueId\":%d,\"date\":\"%s\"}", venueId, date), result);
        return result;
    }

    @Tool(description = "检查某场地指定时间段是否有空位，返回是否可预约")
    public String checkSeatAvailability(
            @ToolParam(description = "场地 id") Long venueId,
            @ToolParam(description = "日期，格式 yyyy-MM-dd") String date,
            @ToolParam(description = "开始时间，格式 HH:mm") String startTime,
            @ToolParam(description = "结束时间，格式 HH:mm") String endTime) {
        CalendarVO calendar = venueService.getCalendar(venueId, date);
        LocalTime start = LocalTime.parse(startTime);
        LocalTime end = LocalTime.parse(endTime);
        boolean ok = calendar.getSlots().stream()
                .filter(s -> !s.getStartTime().isBefore(start) && s.getStartTime().isBefore(end))
                .allMatch(s -> Boolean.TRUE.equals(s.getAvailable()));
        String result = ok
                ? String.format("%s %s-%s 可以预约。", date, startTime, endTime)
                : String.format("%s %s-%s 已被占用，请换一个时段。", date, startTime, endTime);
        AgentContext.record("checkSeatAvailability",
                String.format("{\"venueId\":%d,\"date\":\"%s\",\"start\":\"%s\",\"end\":\"%s\"}",
                        venueId, date, startTime, endTime), result);
        return result;
    }

    @Tool(description = "计算某场地指定时间段的预约费用（元）")
    public String calculateBookingFee(
            @ToolParam(description = "场地 id") Long venueId,
            @ToolParam(description = "日期，格式 yyyy-MM-dd") String date,
            @ToolParam(description = "开始时间，格式 HH:mm") String startTime,
            @ToolParam(description = "结束时间，格式 HH:mm") String endTime) {
        LocalDateTime start = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(startTime));
        LocalDateTime end = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(endTime));
        BigDecimal fee = priceService.calculate(venueId, start, end);
        String result = String.format("%s %s-%s 的费用为 %s 元。", date, startTime, endTime, fee);
        AgentContext.record("calculateBookingFee",
                String.format("{\"venueId\":%d,\"date\":\"%s\",\"start\":\"%s\",\"end\":\"%s\"}",
                        venueId, date, startTime, endTime), result);
        return result;
    }

    @Tool(description = "为用户创建预约（需用户已确认时段与价格），返回预约号与金额")
    public String createReservation(
            @ToolParam(description = "场地 id") Long venueId,
            @ToolParam(description = "日期，格式 yyyy-MM-dd") String date,
            @ToolParam(description = "开始时间，格式 HH:mm") String startTime,
            @ToolParam(description = "结束时间，格式 HH:mm") String endTime) {
        Long userId = AgentContext.userId();
        if (userId == null) {
            return "当前会话没有识别到用户，无法创建预约。";
        }
        String params = String.format("{\"venueId\":%d,\"date\":\"%s\",\"start\":\"%s\",\"end\":\"%s\"}",
                venueId, date, startTime, endTime);
        CreateReservationDTO dto = new CreateReservationDTO();
        dto.setVenueId(venueId);
        dto.setReservationDate(LocalDate.parse(date));
        dto.setStartTime(LocalTime.parse(startTime));
        dto.setEndTime(LocalTime.parse(endTime));
        try {
            ReservationVO vo = reservationService.create(userId, dto);
            String result = String.format(
                    "预约成功：预约号 %s，%s %s-%s，金额 %s 元，状态 %s，请在 15 分钟内支付。",
                    vo.getReservationNo(), date, startTime, endTime, vo.getAmount(), vo.getStatus());
            AgentContext.record("createReservation", params, result);
            return result;
        } catch (Exception e) {
            String result = "预约失败：" + e.getMessage();
            AgentContext.record("createReservation", params, result);
            return result;
        }
    }

    @Tool(description = "按预约号查询预约状态，预约号形如 R000001")
    public String queryReservation(
            @ToolParam(description = "预约号，形如 R000001") String reservationNo) {
        try {
            Long id = parseReservationNo(reservationNo);
            ReservationVO vo = reservationService.getById(id);
            String result = String.format("预约 %s：%s %s-%s，场地 %s，金额 %s 元，状态 %s。",
                    vo.getReservationNo(), vo.getReservationDate(),
                    format(vo.getStartTime()), format(vo.getEndTime()),
                    vo.getVenueName(), vo.getAmount(), statusText(vo.getStatus()));
            AgentContext.record("queryReservation",
                    String.format("{\"reservationNo\":\"%s\"}", reservationNo), result);
            return result;
        } catch (Exception e) {
            return "没有找到该预约：" + e.getMessage();
        }
    }

    @Tool(description = "按订单号查询订单状态，订单号形如 O1789...")
    public String queryOrder(@ToolParam(description = "订单号") String orderNo) {
        try {
            OrderVO vo = orderService.getByOrderNo(orderNo);
            String result = String.format("订单 %s：金额 %s 元，状态 %s。",
                    vo.getOrderNo(), vo.getAmount(), vo.getStatus());
            AgentContext.record("queryOrder",
                    String.format("{\"orderNo\":\"%s\"}", orderNo), result);
            return result;
        } catch (Exception e) {
            return "没有找到该订单：" + e.getMessage();
        }
    }

    // ==================== 内部方法 ====================

    private String slotText(TimeSlotVO slot) {
        return String.format("%s-%s（%s元）", format(slot.getStartTime()),
                format(slot.getEndTime()), slot.getPrice());
    }

    private String format(LocalTime time) {
        return time == null ? "" : time.format(HM);
    }

    private String statusText(ReservationStatus status) {
        return status == null ? "未知" : status.getDescription();
    }

    /** 去掉前缀 R，转成主键 id */
    private Long parseReservationNo(String no) {
        if (no == null || no.isBlank()) {
            throw new IllegalArgumentException("预约号为空");
        }
        return Long.parseLong(no.trim().replaceAll("^[Rr]", ""));
    }
}
