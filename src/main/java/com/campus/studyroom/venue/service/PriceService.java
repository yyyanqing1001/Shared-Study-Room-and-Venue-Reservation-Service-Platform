package com.campus.studyroom.venue.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface PriceService {

    BigDecimal calculate(Long venueId, LocalDateTime start, LocalDateTime end);
}
