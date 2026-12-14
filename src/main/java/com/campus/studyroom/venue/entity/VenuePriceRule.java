package com.campus.studyroom.venue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * 场地计价规则（A同学负责）。
 * 真实表 venue_price_rules：venue_id / start_time / end_time / user_type / price。
 * price 表示该时段内「每小时单价」，ALL 表示不区分用户类型。
 */
@Data
@TableName("venue_price_rules")
public class VenuePriceRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long venueId;

    /** 规则生效的起始时刻（日内） */
    @TableField("start_time")
    private LocalTime startTime;

    /** 规则生效的结束时刻（日内） */
    @TableField("end_time")
    private LocalTime endTime;

    /** ALL / USER / OPERATOR … */
    private String userType;

    /** 每小时单价 */
    private BigDecimal price;
}
