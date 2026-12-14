package com.campus.studyroom.venue.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import com.campus.studyroom.venue.service.PriceService;
import com.campus.studyroom.venue.entity.VenuePriceRule;
import com.campus.studyroom.venue.mapper.VenuePriceRuleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 计价实现（A同学负责）。
 *
 * 规则来自 venue_price_rules：venue_id + start_time/end_time 时段 + user_type + price（每小时单价）。
 * 计算方式：把预约区间按计价规则的时段切开，逐段按「单价 × 该段时长小时数」累加。
 * 找不到任何规则时返回 0（上层 ReservationServiceImpl 会用场地基准价兜底）。
 */
@Service
@RequiredArgsConstructor
public class PriceServiceImpl implements PriceService {

    private final VenuePriceRuleMapper priceRuleMapper;

    @Override
    public BigDecimal calculate(Long venueId, LocalDateTime start, LocalDateTime end) {
        if (venueId == null || start == null || end == null || !start.isBefore(end)) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "计费时间区间不合法");
        }
        List<VenuePriceRule> rules = rulesOf(venueId);
        if (rules.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal total = BigDecimal.ZERO;
        LocalTime startClock = start.toLocalTime();
        LocalTime endClock = end.toLocalTime();
        long totalMinutes = Duration.between(start, end).toMinutes();
        // 跨零点按到当天 24:00 处理，再补次日 00:00 起算
        if (!endClock.isAfter(startClock) || totalMinutes <= 0) {
            endClock = LocalTime.MAX;
        }

        for (VenuePriceRule rule : rules) {
            LocalTime from = max(startClock, rule.getStartTime());
            LocalTime to = min(endClock, rule.getEndTime());
            if (from == null || to == null || !from.isBefore(to)) {
                continue;
            }
            long minutes = Duration.between(from, to).toMinutes();
            BigDecimal hours = BigDecimal.valueOf(minutes)
                    .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
            total = total.add(rule.getPrice().multiply(hours));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    /** 场地所有计价规则，按开始时刻升序 */
    public List<VenuePriceRule> rulesOf(Long venueId) {
        return priceRuleMapper.selectList(new LambdaQueryWrapper<VenuePriceRule>()
                .eq(VenuePriceRule::getVenueId, venueId)
                .orderByAsc(VenuePriceRule::getStartTime));
    }

    private LocalTime max(LocalTime a, LocalTime b) {
        if (a == null) {
            return b;
        }
        return b == null ? a : (a.isAfter(b) ? a : b);
    }

    private LocalTime min(LocalTime a, LocalTime b) {
        if (a == null) {
            return b;
        }
        return b == null ? a : (a.isBefore(b) ? a : b);
    }
}
