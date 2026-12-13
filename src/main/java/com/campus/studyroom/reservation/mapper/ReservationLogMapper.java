package com.campus.studyroom.reservation.mapper;

import com.campus.studyroom.reservation.entity.ReservationLog;

/**
 * 预约日志表数据访问（B同学负责）。
 * MyBatis-Plus 依赖已就绪，下一步：
 *   1. 加 @Mapper 注解并继承 BaseMapper<ReservationLog>；
 *   2. 每次状态变更（创建/支付/取消/超时）都写一条日志，记录 action、
 *      fromStatus、toStatus、operatorId，供审计和问题排查。
 */
public interface ReservationLogMapper {
}
