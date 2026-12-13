package com.campus.studyroom.reservation.mapper;

import com.campus.studyroom.reservation.entity.Reservation;

/**
 * 预约表数据访问（B同学负责）。
 * MyBatis-Plus 依赖已就绪（D同学已加入 pom），下一步：
 *   1. 加 @Mapper 注解并继承 BaseMapper<Reservation>，获得基础 CRUD；
 *   2. 冲突检测建议在此加自定义查询方法：按 venue_id + reservation_date + 状态过滤，
 *      再用时间区间重叠条件筛选（具体 SQL 见 docs/B-预约与订单模块.md §6）。
 */
public interface ReservationMapper {
}
