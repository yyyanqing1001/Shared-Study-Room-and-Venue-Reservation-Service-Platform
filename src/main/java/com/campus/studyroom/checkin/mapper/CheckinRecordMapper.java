package com.campus.studyroom.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.checkin.entity.CheckinRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 签到记录。
 * <p>
 * 实际表没有 user_id / venue_id，所以「我的记录」用 JOIN reservations 过滤；
 * 在场时长不落库，用 TIMESTAMPDIFF 现算后映射到派生字段。
 */
@Mapper
public interface CheckinRecordMapper extends BaseMapper<CheckinRecord> {

    @Select("SELECT * FROM checkin_records WHERE reservation_id = #{reservationId}")
    CheckinRecord selectByReservationId(@Param("reservationId") Long reservationId);

    /**
     * 签退只允许写一次：带上 checkout_time IS NULL 前置条件，
     * 并发重复签退时只有第一条 UPDATE 能命中。
     */
    @Update("UPDATE checkin_records SET checkout_time = #{checkoutTime}, status = #{status} "
            + "WHERE id = #{id} AND checkout_time IS NULL")
    int checkoutOnce(@Param("id") Long id,
                     @Param("checkoutTime") LocalDateTime checkoutTime,
                     @Param("status") String status);

    /** 定时任务用：已签到但还没签退的记录 */
    @Select("SELECT * FROM checkin_records WHERE checkout_time IS NULL")
    List<CheckinRecord> selectOpenRecords();

    /**
     * 我的签到记录：联表拿用户、场地、预约时段，在场时长现算。
     * 表里没有的列用别名映射到实体的派生字段。
     */
    @Select("""
            SELECT cr.id, cr.reservation_id AS reservationId,
                   cr.checkin_time AS checkinTime, cr.checkout_time AS checkoutTime,
                   cr.status, cr.created_at AS createTime,
                   r.user_id AS userId, r.venue_id AS venueId
            FROM checkin_records cr
            JOIN reservations r ON r.id = cr.reservation_id
            WHERE r.user_id = #{userId}
            ORDER BY cr.checkin_time DESC
            LIMIT #{limit}
            """)
    List<CheckinRecord> selectByUserId(@Param("userId") Long userId, @Param("limit") int limit);
}
