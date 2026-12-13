package com.campus.studyroom.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 一次性签到凭证（D同学）。
 * <p>
 * 二维码内容只放 {@link #token}，不暴露预约 ID；
 * {@link #used} 是防重放的开关，签到成功后置 TRUE 并把 {@link #recordId} 回填。
 */
@Data
@TableName("checkin_tokens")
public class CheckinToken {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reservationId;

    private String token;

    private LocalDateTime expireTime;

    private Boolean used;

    private LocalDateTime usedTime;

    /** 消费后写入的 checkin_records.id，便于审计追溯 */
    private Long recordId;

    private LocalDateTime createTime;
}
