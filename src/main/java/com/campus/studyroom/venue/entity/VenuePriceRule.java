package com.campus.studyroom.venue.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class VenuePriceRule {

    private Long id;
    private Long venueId;
    private String ruleName;
    private BigDecimal price;
    private LocalDate effectiveDate;
    private String remark;
}
