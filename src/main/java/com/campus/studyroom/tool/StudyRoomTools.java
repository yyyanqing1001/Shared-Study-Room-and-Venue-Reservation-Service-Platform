package com.campus.studyroom.tool;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.service.ReservationService;
import com.campus.studyroom.venue.dto.CalendarVO;
import com.campus.studyroom.venue.dto.TimeSlotVO;
import com.campus.studyroom.venue.dto.VenueQueryDTO;
import com.campus.studyroom.venue.service.PriceService;
import com.campus.studyroom.venue.service.VenueService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * AI 可调用工具（C同学负责）
 */
@Component
public class StudyRoomTools {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Autowired private VenueService venueService; // A同学
    @Autowired private ReservationService reservationService; // B同学
    @Autowired private PriceService priceService; // A同学

    @Tool(description = "根据用户所在区域和期望容纳人数，搜索符合条件的可用自习室或会议室。")
    public Object searchStudyRooms(String area, Integer capacity) {
        VenueQueryDTO query = new VenueQueryDTO();
        query.setKeyword(area);
        query.setMinCapacity(capacity);
        return venueService.list(query);
    }

    @Tool(description = "查询指定场地在特定时间段内是否有空余。参数格式：场地ID、开始时间(yyyy-MM-dd HH:mm)、结束时间(yyyy-MM-dd HH:mm)。")
    public String checkSeatAvailability(Long venueId, String startTime, String endTime) {
        LocalDateTime start = parseDateTime(startTime);
        LocalDateTime end = parseDateTime(endTime);

        CalendarVO calendar = venueService.getCalendar(venueId, start.toLocalDate().toString());
        List<TimeSlotVO> slots = calendar.getSlots();
        if (slots == null || slots.isEmpty()) {
            return "该日期没有可查询的时段";
        }

        boolean available = slots.stream().anyMatch(slot -> Boolean.TRUE.equals(slot.getAvailable())
                && !slot.getStartTime().isBefore(start.toLocalTime())
                && !slot.getEndTime().isAfter(end.toLocalTime()));
        return available ? "该时间段有空位" : "该时间段已满";
    }

    @Tool(description = "计算预约特定场地和时段的费用，返回总价。参数格式：场地ID、开始时间(yyyy-MM-dd HH:mm)、结束时间(yyyy-MM-dd HH:mm)。")
    public Object calculateBookingFee(Long venueId, String startTime, String endTime) {
        return priceService.calculate(venueId, parseDateTime(startTime), parseDateTime(endTime));
    }

    @Tool(description = "为当前登录用户创建场地预约订单。参数格式：场地ID、开始时间(yyyy-MM-dd HH:mm)、结束时间(yyyy-MM-dd HH:mm)。")
    public Object createReservation(Long venueId, String startTime, String endTime) {
        LocalDateTime start = parseDateTime(startTime);
        LocalDateTime end = parseDateTime(endTime);

        CreateReservationDTO dto = new CreateReservationDTO();
        dto.setVenueId(venueId);
        dto.setReservationDate(start.toLocalDate());
        dto.setStartTime(start.toLocalTime());
        dto.setEndTime(end.toLocalTime());

        try {
            return reservationService.create(currentUserId(), dto);
        } catch (Exception e) {
            // 抢座失败时把原因返回给 AI，让 AI 如实告知用户
            return "预约失败：" + e.getMessage();
        }
    }

    @Tool(description = "查询当前登录用户的所有有效预约记录。")
    public Object getMyReservations() {
        return reservationService.listMine(currentUserId());
    }

    private Long currentUserId() {
        // 【安全红线】必须从 SecurityContext 拿当前登录的 userId
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new BizException("未登录，无法执行预约相关操作");
        }
        return Long.valueOf(authentication.getPrincipal().toString());
    }

    private LocalDateTime parseDateTime(String value) {
        return LocalDateTime.parse(value.trim().replace('T', ' '), DATE_TIME_FORMATTER);
    }
}