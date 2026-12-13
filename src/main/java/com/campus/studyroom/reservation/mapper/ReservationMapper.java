package com.campus.studyroom.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.reservation.entity.Reservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预约表数据访问（B同学负责）。
 *
 * 与真实表对齐：reservations 只有 start_time / end_time（datetime），没有 reservation_date。
 * 冲突判定：同场地、状态非 CANCELLED/EXPIRED，且时间区间重叠
 * （已有.start_time &lt; 新.end_time AND 已有.end_time &gt; 新.start_time）。
 */
@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {

    /** 统计与给定区间重叠的预约数量，&gt;0 表示时段被占用 */
    @Select("SELECT COUNT(*) FROM reservations "
            + "WHERE venue_id = #{venueId} AND status NOT IN ('CANCELLED', 'EXPIRED') "
            + "AND start_time < #{endAt} AND end_time > #{startAt}")
    int countOverlap(@Param("venueId") Long venueId,
                     @Param("startAt") LocalDateTime startAt,
                     @Param("endAt") LocalDateTime endAt);

    /** 取与给定区间重叠的预约，用于日历页一次性算出占用情况 */
    @Select("SELECT * FROM reservations "
            + "WHERE venue_id = #{venueId} AND status NOT IN ('CANCELLED', 'EXPIRED') "
            + "AND start_time < #{endAt} AND end_time > #{startAt}")
    List<Reservation> selectOverlaps(@Param("venueId") Long venueId,
                                     @Param("startAt") LocalDateTime startAt,
                                     @Param("endAt") LocalDateTime endAt);
}
