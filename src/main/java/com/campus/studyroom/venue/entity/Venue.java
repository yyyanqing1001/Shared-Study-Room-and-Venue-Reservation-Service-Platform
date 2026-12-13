package com.campus.studyroom.venue.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class Venue {

    private Long id;
    private String name;
    private String type;
    private String location;
    private Integer capacity;
    private BigDecimal basePrice;
    private String description;
    private Integer status;
    private LocalTime openTime;
    private LocalTime closeTime;
    private LocalDateTime createTime;
}
