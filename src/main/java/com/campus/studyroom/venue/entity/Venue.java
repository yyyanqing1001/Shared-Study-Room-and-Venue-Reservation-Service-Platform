package com.campus.studyroom.venue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 场地实体（A同学负责）。
 * 按 stdyroom.venues 真实结构映射：name / type / address / capacity / facilities / status / created_at / updated_at。
 *
 * 以下字段表里没有，由场地服务从关联表派生后回填（不落库）：
 * <ul>
 *   <li>basePrice —— 取 venue_price_rules 的最低价</li>
 *   <li>openTime / closeTime —— 取 venue_opening_rules 的最早开始 / 最晚结束</li>
 * </ul>
 * location、description 是前端字段名，分别映射到 address、facilities。
 */
@Data
@TableName("venues")
public class Venue {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String type;

    /** 前端叫 location，库里叫 address */
    @TableField("address")
    private String location;

    private Integer capacity;

    /** 前端叫 description，库里叫 facilities */
    @TableField("facilities")
    private String description;

    /** AVAILABLE / DISABLED …（库中是 varchar） */
    private String status;

    /** 派生：每小时最低价 */
    @TableField(exist = false)
    private BigDecimal basePrice;

    /** 派生：开放起始时间 */
    @TableField(exist = false)
    private LocalTime openTime;

    /** 派生：开放结束时间 */
    @TableField(exist = false)
    private LocalTime closeTime;

    @TableField("created_at")
    private LocalDateTime createTime;

    @TableField("updated_at")
    private LocalDateTime updateTime;
}
