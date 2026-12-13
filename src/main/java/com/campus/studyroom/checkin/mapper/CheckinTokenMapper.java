package com.campus.studyroom.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.checkin.entity.CheckinToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 签到凭证 Mapper（D同学）。
 * <p>
 * 关键：{@link #consume} 用条件更新做「原子占用」，
 * 只有 used=false 的那一次能成功，其余并发请求影响行数为 0 —— 防重放的第一道闸。
 */
@Mapper
public interface CheckinTokenMapper extends BaseMapper<CheckinToken> {

    @Update("UPDATE checkin_tokens SET used = TRUE, used_time = #{now} "
            + "WHERE token = #{token} AND used = FALSE")
    int consume(@Param("token") String token, @Param("now") LocalDateTime now);

    @Update("UPDATE checkin_tokens SET used = TRUE, used_time = #{now}, record_id = #{recordId} "
            + "WHERE token = #{token} AND used = FALSE")
    int consumeWithRecord(@Param("token") String token,
                          @Param("now") LocalDateTime now,
                          @Param("recordId") Long recordId);

    /** 生成新凭证前作废旧凭证，保证一码一用 */
    @Update("UPDATE checkin_tokens SET used = TRUE, used_time = #{now} "
            + "WHERE reservation_id = #{reservationId} AND used = FALSE")
    int invalidateByReservation(@Param("reservationId") Long reservationId,
                               @Param("now") LocalDateTime now);
}
