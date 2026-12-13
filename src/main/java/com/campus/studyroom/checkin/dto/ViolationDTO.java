package com.campus.studyroom.checkin.dto;

import lombok.Data;

@Data
public class ViolationDTO {

    private Long userId;
    private Long reservationId;
    private String type;
    private String reason;
    private String penalty;
}
