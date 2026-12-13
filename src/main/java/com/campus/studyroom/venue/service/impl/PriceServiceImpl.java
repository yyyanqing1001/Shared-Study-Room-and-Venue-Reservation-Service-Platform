package com.campus.studyroom.venue.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.venue.service.PriceService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class PriceServiceImpl implements PriceService {

    @Override
    public BigDecimal calculate(Long venueId, LocalDateTime start, LocalDateTime end) {
        throw new BizException("计价逻辑待实现");
    }
}
