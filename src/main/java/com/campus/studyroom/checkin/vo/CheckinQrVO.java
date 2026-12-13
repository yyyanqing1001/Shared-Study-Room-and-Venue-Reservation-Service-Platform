package com.campus.studyroom.checkin.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class CheckinQrVO {

    private Long reservationId;
    private String reservationNo;
    private String venueName;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    /** 一次性签到码 */
    private String token;
    /** 二维码内容（只有 token，不含预约 ID） */
    private String qrContent;
    /** data:image/png;base64,... */
    private String qrImage;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
}
