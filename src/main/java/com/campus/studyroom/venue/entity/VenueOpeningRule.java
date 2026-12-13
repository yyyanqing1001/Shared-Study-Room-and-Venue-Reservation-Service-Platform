package com.campus.studyroom.venue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalTime;

/**
 * 场地开放规则（A同学负责）。
 * 真实表 venue_opening_rules：venue_id / day_of_week / start_time / end_time / created_at。
 * 实体里的 openTime / closeTime 是旧字段名，这里映射到 start_time / end_time，保持上层调用不变。
 */
@Data
@TableName("venue_opening_rules")
public class VenueOpeningRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long venueId;

    /** 1 = 周一 … 7 = 周日 */
    private Integer dayOfWeek;

    @TableField("start_time")
    private LocalTime openTime;

    @TableField("end_time")
    private LocalTime closeTime;

    /** 表里没有该列，保留给上层表达「当天不开放」 */
    @TableField(exist = false)
    private Boolean closed;

    @TableField(exist = false)
    private String remark;
}
