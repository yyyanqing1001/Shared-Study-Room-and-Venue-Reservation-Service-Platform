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
 * 签到记录 Mapper（D同学）。
 */
@Mapper
public interface CheckinRecordMapper extends BaseMapper<CheckinRecord> {

    @Select("SELECT * FROM checkin_records WHERE reservation_id = #{reservationId}")
    CheckinRecord selectByReservationId(@Param("reservationId") Long reservationId);

    /** 签退时只允许「已签到且未签退」的记录被写入一次，防止并发重复签退 */
    @Update("UPDATE checkin_records SET checkout_time = #{checkoutTime}, stay_minutes = #{stayMinutes}, "
            + "checkout_result = #{result}, update_time = #{checkoutTime} "
            + "WHERE id = #{id} AND checkout_time IS NULL")
    int checkoutOnce(@Param("id") Long id,
                     @Param("checkoutTime") LocalDateTime checkoutTime,
                     @Param("stayMinutes") Integer stayMinutes,
                     @Param("result") String result);

    /** 定时任务用：已签到但过了预约结束时间仍未签退 */
    @Select("SELECT * FROM checkin_records WHERE checkout_time IS NULL")
    List<CheckinRecord> selectOpenRecords();
}
