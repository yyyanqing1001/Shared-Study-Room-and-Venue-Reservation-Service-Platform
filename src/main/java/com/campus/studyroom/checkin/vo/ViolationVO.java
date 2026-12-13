package com.campus.studyroom.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 违规记录展示对象（D同学），带联表查出的预约号 / 场地名 / 用户名。
 */
@Data
public class ViolationVO {

    private Long id;

    private Long userId;

    private Long reservationId;

    /** NO_SHOW / OVERTIME / LATE / ABUSE */
    private String type;

    private String reason;

    private String penalty;

    /** EFFECTIVE / REVOKED */
    private String status;

    private String appealStatus;

    private String appealReason;

    private LocalDateTime appealTime;

    private String appealHandleRemark;

    private LocalDateTime appealHandleTime;

    private LocalDateTime occurTime;

    private LocalDateTime createTime;

    private String reservationNo;

    private String venueName;

    private String username;

    /** 类型中文名，方便前端直接展示 */
    public String getTypeDesc() {
        if (type == null) {
            return "-";
        }
        return switch (type) {
            case "NO_SHOW" -> "爽约未签到";
            case "OVERTIME" -> "超时未离场";
            case "LATE" -> "迟到签到";
            case "ABUSE" -> "凭证滥用";
            default -> type;
        };
    }

    /** 申诉状态中文名 */
    public String getAppealStatusDesc() {
        if (appealStatus == null) {
            return "未申诉";
        }
        return switch (appealStatus) {
            case "PENDING" -> "申诉待处理";
            case "APPROVED" -> "申诉已通过";
            case "REJECTED" -> "申诉被驳回";
            default -> "未申诉";
        };
    }
}
