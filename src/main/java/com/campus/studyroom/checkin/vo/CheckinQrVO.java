package com.campus.studyroom.checkin.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 签到二维码返回体（D同学）。
 * <p>
 * qrContent 就是一次性随机 token —— 不含预约 ID、不含用户信息；
 * qrImage 是后端用 ZXing 直接画好的 PNG（data URL），前端 <img> 一贴即可。
 */
@Data
public class CheckinQrVO {

    private Long reservationId;

    private String reservationNo;

    private String venueName;

    private LocalDate reservationDate;

    private LocalTime startTime;

    private LocalTime endTime;

    private String token;

    private String qrContent;

    private String qrImage;

    private LocalDateTime expireTime;

    private LocalDateTime createTime;
}
