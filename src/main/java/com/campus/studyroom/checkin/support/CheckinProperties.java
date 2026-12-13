package com.campus.studyroom.checkin.support;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 签到规则参数（D同学），可通过 application.properties 覆盖。
 * <pre>
 * studyroom.checkin.early-minutes=30           最早可提前多少分钟签到
 * studyroom.checkin.late-grace-minutes=15      开始后多少分钟内签到不算迟到
 * studyroom.checkin.token-ttl-minutes=10       签到码自身有效期（另受预约结束时间约束）
 * studyroom.checkin.no-show-grace-minutes=15   开始后多少分钟仍未签到 → 爽约
 * studyroom.checkin.overdue-grace-minutes=30   结束后多少分钟仍未签退 → 超时违规
 * studyroom.checkin.scheduled-enabled=true     是否开启超时/爽约定时扫描
 * </pre>
 */
@Data
@Component
@ConfigurationProperties(prefix = "studyroom.checkin")
public class CheckinProperties {

    /** 最早可提前多少分钟签到 */
    private int earlyMinutes = 30;

    /** 预约开始后多少分钟内签到不算迟到 */
    private int lateGraceMinutes = 15;

    /** 签到凭证自身有效期（分钟），同时不会超过预约结束时间 */
    private int tokenTtlMinutes = 10;

    /** 预约开始后多少分钟仍未签到判定爽约 */
    private int noShowGraceMinutes = 15;

    /** 预约结束后多少分钟仍未签退判定超时 */
    private int overdueGraceMinutes = 30;

    /** 是否启用定时扫描（测试环境可关掉） */
    private boolean scheduledEnabled = true;
}
