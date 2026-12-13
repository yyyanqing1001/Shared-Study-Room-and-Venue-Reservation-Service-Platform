package com.campus.studyroom.checkin.support;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 签到窗口 / 违规宽限配置，均可通过 application.properties 覆盖。
 */
@Getter
@Component
public class CheckinProperties {

    /** 允许提前多少分钟签到 */
    @Value("${checkin.early-minutes:30}")
    private int earlyMinutes;

    /** 签到码有效期（分钟） */
    @Value("${checkin.token-ttl-minutes:15}")
    private int tokenTtlMinutes;

    /** 迟到宽限（分钟） */
    @Value("${checkin.late-grace-minutes:5}")
    private int lateGraceMinutes;

    /** 爽约判定宽限（分钟） */
    @Value("${checkin.no-show-grace-minutes:15}")
    private int noShowGraceMinutes;

    /** 超时未签退宽限（分钟） */
    @Value("${checkin.overdue-grace-minutes:10}")
    private int overdueGraceMinutes;
}
