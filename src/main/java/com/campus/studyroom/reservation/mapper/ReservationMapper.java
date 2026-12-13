package com.campus.studyroom.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.reservation.entity.Reservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 预约表数据访问（B同学负责）。
 * 冲突检测：同场地、同日期、状态非 CANCELLED/EXPIRED，
 * 且时间区间重叠（已有.start < 新.end AND 已有.end > 新.start）即视为冲突。
 * 继承 BaseMapper 后自动获得 insert/updateById/selectById/selectList 等 CRUD 方法。
 * 维护：ljy
 */
@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {

    /**
     * 统计某场地某日期某时段的重叠预约数量（用于创建预约的冲突检测）。
     * 返回 > 0 表示该时段已被占用。
     */
    @Select("SELECT COUNT(*) FROM reservations " +
            "WHERE venue_id = #{venueId} AND reservation_date = #{date} " +
            "AND status NOT IN ('CANCELLED', 'EXPIRED') " +
            "AND start_time < #{endTime} AND end_time > #{startTime}")
    int countConflict(@Param("venueId") Long venueId,
                      @Param("date") LocalDate date,
                      @Param("startTime") LocalTime startTime,
                      @Param("endTime") LocalTime endTime);
}
