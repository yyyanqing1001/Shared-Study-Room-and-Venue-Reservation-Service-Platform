package com.campus.studyroom.venue.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import com.campus.studyroom.reservation.entity.Reservation;
import com.campus.studyroom.reservation.mapper.ReservationMapper;
import com.campus.studyroom.venue.dto.CalendarVO;
import com.campus.studyroom.venue.dto.TimeSlotVO;
import com.campus.studyroom.venue.dto.VenueQueryDTO;
import com.campus.studyroom.venue.entity.Venue;
import com.campus.studyroom.venue.entity.VenueOpeningRule;
import com.campus.studyroom.venue.entity.VenuePriceRule;
import com.campus.studyroom.venue.mapper.VenueMapper;
import com.campus.studyroom.venue.mapper.VenueOpeningRuleMapper;
import com.campus.studyroom.venue.mapper.VenuePriceRuleMapper;
import com.campus.studyroom.venue.service.VenueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 场地业务实现（A同学负责）。
 *
 * 真实表：venues（name/type/address/capacity/facilities/status）、
 * venue_opening_rules（day_of_week + start_time/end_time）、
 * venue_price_rules（时段 + 每小时单价）、venue_blackout_dates（停用日期）。
 *
 * 场地本身的「基准价 / 开放时间」表里没有，这里从规则表派生后回填到返回体。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VenueServiceImpl implements VenueService {

    /** 没有配置开放规则时的默认营业时间 */
    private static final LocalTime DEFAULT_OPEN = LocalTime.of(8, 0);
    private static final LocalTime DEFAULT_CLOSE = LocalTime.of(22, 0);

    private final VenueMapper venueMapper;
    private final VenueOpeningRuleMapper openingRuleMapper;
    private final VenuePriceRuleMapper priceRuleMapper;
    private final ReservationMapper reservationMapper;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public List<Venue> list(VenueQueryDTO query) {
        VenueQueryDTO condition = query == null ? new VenueQueryDTO() : query;
        LambdaQueryWrapper<Venue> wrapper = new LambdaQueryWrapper<>();
        String keyword = trimToNull(condition.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like(Venue::getName, keyword)
                    .or().like(Venue::getLocation, keyword)
                    .or().like(Venue::getDescription, keyword));
        }
        String type = trimToNull(condition.getType());
        if (type != null) {
            wrapper.eq(Venue::getType, type);
        }
        if (condition.getMinCapacity() != null) {
            wrapper.ge(Venue::getCapacity, condition.getMinCapacity());
        }
        if (condition.getMaxCapacity() != null) {
            wrapper.le(Venue::getCapacity, condition.getMaxCapacity());
        }
        wrapper.orderByAsc(Venue::getId);

        List<Venue> venues = venueMapper.selectList(wrapper);
        venues.forEach(this::enrich);
        return venues;
    }

    @Override
    public Venue getById(Long id) {
        Venue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "场地不存在");
        }
        enrich(venue);
        return venue;
    }

    @Override
    public CalendarVO getCalendar(Long venueId, String date) {
        Venue venue = getById(venueId);

        LocalDate day;
        try {
            day = LocalDate.parse(date);
        } catch (Exception e) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "日期格式应为 yyyy-MM-dd");
        }

        // 1. 当天开放时间：优先取星期规则，没有则用场地默认值
        int dayOfWeek = day.getDayOfWeek().getValue();
        List<VenueOpeningRule> dayRules = openingRuleMapper.selectList(
                new LambdaQueryWrapper<VenueOpeningRule>()
                        .eq(VenueOpeningRule::getVenueId, venueId)
                        .eq(VenueOpeningRule::getDayOfWeek, dayOfWeek));
        LocalTime open = venue.getOpenTime() == null ? DEFAULT_OPEN : venue.getOpenTime();
        LocalTime close = venue.getCloseTime() == null ? DEFAULT_CLOSE : venue.getCloseTime();
        if (!dayRules.isEmpty()) {
            open = dayRules.stream().map(VenueOpeningRule::getOpenTime)
                    .filter(t -> t != null).min(LocalTime::compareTo).orElse(open);
            close = dayRules.stream().map(VenueOpeningRule::getCloseTime)
                    .filter(t -> t != null).max(LocalTime::compareTo).orElse(close);
        }
        if (!open.isBefore(close)) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "场地开放时间配置有误");
        }

        // 2. 停用日：整天不可约
        boolean blackout = false;
        try {
            Integer hits = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM venue_blackout_dates WHERE venue_id = ? AND blackout_date = ?",
                    Integer.class, venueId, day);
            blackout = hits != null && hits > 0;
        } catch (Exception e) {
            // 表不存在时不影响主流程
            log.debug("查询停用日失败：{}", e.getMessage());
        }

        // 3. 当天已有预约，用于判断每小时是否可用
        List<Reservation> booked = blackout
                ? Collections.emptyList()
                : reservationMapper.selectOverlaps(venueId, day.atTime(open), day.atTime(close));

        // 4. 计价规则
        List<VenuePriceRule> priceRules = priceRuleMapper.selectList(
                new LambdaQueryWrapper<VenuePriceRule>()
                        .eq(VenuePriceRule::getVenueId, venueId)
                        .orderByAsc(VenuePriceRule::getStartTime));
        BigDecimal fallbackPrice = venue.getBasePrice() == null
                ? BigDecimal.ZERO : venue.getBasePrice();

        // 5. 按整点切时段
        List<TimeSlotVO> slots = new ArrayList<>();
        LocalTime cursor = open;
        while (cursor.plusHours(1).compareTo(close) <= 0) {
            LocalDateTime slotStart = day.atTime(cursor);
            LocalDateTime slotEnd = slotStart.plusHours(1);
            TimeSlotVO slot = new TimeSlotVO();
            slot.setStartTime(cursor);
            slot.setEndTime(cursor.plusHours(1));
            boolean occupied = booked.stream().anyMatch(r ->
                    r.getStartTime() != null && r.getEndTime() != null
                            && r.getStartTime().isBefore(slotEnd) && r.getEndTime().isAfter(slotStart));
            slot.setAvailable(!occupied && !blackout);
            slot.setPrice(priceAt(priceRules, cursor, fallbackPrice));
            slots.add(slot);
            cursor = cursor.plusHours(1);
        }

        CalendarVO vo = new CalendarVO();
        vo.setDate(day);
        vo.setVenueId(venueId);
        vo.setSlots(slots);
        return vo;
    }

    // ==================== 内部方法 ====================

    /** 回填派生字段：基准价 = 规则最低单价；开放时间 = 所有规则的最早开始 / 最晚结束 */
    private void enrich(Venue venue) {
        List<VenuePriceRule> priceRules = priceRuleMapper.selectList(
                new LambdaQueryWrapper<VenuePriceRule>()
                        .eq(VenuePriceRule::getVenueId, venue.getId()));
        venue.setBasePrice(priceRules.stream()
                .map(VenuePriceRule::getPrice)
                .filter(p -> p != null)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO));

        List<VenueOpeningRule> rules = openingRuleMapper.selectList(
                new LambdaQueryWrapper<VenueOpeningRule>()
                        .eq(VenueOpeningRule::getVenueId, venue.getId()));
        if (rules.isEmpty()) {
            venue.setOpenTime(DEFAULT_OPEN);
            venue.setCloseTime(DEFAULT_CLOSE);
        } else {
            venue.setOpenTime(rules.stream().map(VenueOpeningRule::getOpenTime)
                    .filter(t -> t != null).min(LocalTime::compareTo).orElse(DEFAULT_OPEN));
            venue.setCloseTime(rules.stream().map(VenueOpeningRule::getCloseTime)
                    .filter(t -> t != null).max(LocalTime::compareTo).orElse(DEFAULT_CLOSE));
        }
    }

    /** 某一时刻对应的每小时单价 */
    private BigDecimal priceAt(List<VenuePriceRule> rules, LocalTime clock, BigDecimal fallback) {
        for (VenuePriceRule rule : rules) {
            if (rule.getStartTime() == null || rule.getEndTime() == null || rule.getPrice() == null) {
                continue;
            }
            if (!clock.isBefore(rule.getStartTime()) && clock.isBefore(rule.getEndTime())) {
                return rule.getPrice();
            }
        }
        return fallback;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
