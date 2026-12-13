package com.campus.studyroom.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.reservation.entity.ReservationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 预约日志表数据访问（B同学负责）。
 * 每次状态变更（创建/支付/取消/超时）写一条日志，记录 action、fromStatus、toStatus、operatorId。
 * 维护：ljy
 */
@Mapper
public interface ReservationLogMapper extends BaseMapper<ReservationLog> {
}
