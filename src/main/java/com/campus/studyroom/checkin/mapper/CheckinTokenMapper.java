package com.campus.studyroom.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.checkin.entity.CheckinToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 签到凭证。防重放的原子闸门在这里：条件更新带 status = 'UNUSED'，
 * 并发下只有一条 UPDATE 能影响 1 行，其余全部 0 行。
 */
@Mapper
public interface CheckinTokenMapper extends BaseMapper<CheckinToken> {

    /** 原子核销：只有一个未被使用的码能从 UNUSED 变 USED */
    @Update("UPDATE checkin_tokens SET status = 'USED' "
            + "WHERE token = #{token} AND status = 'UNUSED'")
    int consume(@Param("token") String token);

    /** 生成新凭证前作废旧凭证，保证一个预约任何时刻只有一张有效码 */
    @Update("UPDATE checkin_tokens SET status = 'EXPIRED' "
            + "WHERE reservation_id = #{reservationId} AND status = 'UNUSED'")
    int invalidateByReservation(@Param("reservationId") Long reservationId);

    /** 清理：已过期但仍标记为 UNUSED 的码统一置 EXPIRED */
    @Update("UPDATE checkin_tokens SET status = 'EXPIRED' "
            + "WHERE status = 'UNUSED' AND expire_at < #{now}")
    int expireOverdue(@Param("now") LocalDateTime now);
}
