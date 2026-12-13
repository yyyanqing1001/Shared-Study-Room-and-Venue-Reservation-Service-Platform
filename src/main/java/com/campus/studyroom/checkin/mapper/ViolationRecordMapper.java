package com.campus.studyroom.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.checkin.entity.ViolationRecord;
import com.campus.studyroom.checkin.vo.ViolationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 违规记录 Mapper（D同学）。
 * <p>
 * 列表查询用 LEFT JOIN 带出预约号 / 场地名 / 用户名，
 * 只读联表，不改动 B/C 同学的表结构与代码。
 */
@Mapper
public interface ViolationRecordMapper extends BaseMapper<ViolationRecord> {

    @Select("""
            <script>
            SELECT vr.id, vr.user_id AS userId, vr.reservation_id AS reservationId,
                   vr.type, vr.reason, vr.penalty, vr.status,
                   vr.appeal_status AS appealStatus, vr.appeal_reason AS appealReason,
                   vr.appeal_time AS appealTime, vr.appeal_handle_remark AS appealHandleRemark,
                   vr.appeal_handle_time AS appealHandleTime, vr.occur_time AS occurTime,
                   vr.create_time AS createTime,
                   r.reservation_no AS reservationNo, v.name AS venueName, u.username AS username
            FROM violation_records vr
            LEFT JOIN reservations r ON r.id = vr.reservation_id
            LEFT JOIN venues v ON v.id = r.venue_id
            LEFT JOIN users u ON u.id = vr.user_id
            WHERE 1 = 1
            <if test="userId != null"> AND vr.user_id = #{userId} </if>
            <if test="type != null and type != ''"> AND vr.type = #{type} </if>
            <if test="status != null and status != ''"> AND vr.status = #{status} </if>
            <if test="appealStatus != null and appealStatus != ''"> AND vr.appeal_status = #{appealStatus} </if>
            ORDER BY vr.create_time DESC, vr.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ViolationVO> selectVoPage(@Param("userId") Long userId,
                                   @Param("type") String type,
                                   @Param("status") String status,
                                   @Param("appealStatus") String appealStatus,
                                   @Param("limit") long limit,
                                   @Param("offset") long offset);

    @Select("""
            <script>
            SELECT COUNT(*) FROM violation_records vr
            WHERE 1 = 1
            <if test="userId != null"> AND vr.user_id = #{userId} </if>
            <if test="type != null and type != ''"> AND vr.type = #{type} </if>
            <if test="status != null and status != ''"> AND vr.status = #{status} </if>
            <if test="appealStatus != null and appealStatus != ''"> AND vr.appeal_status = #{appealStatus} </if>
            </script>
            """)
    long countVo(@Param("userId") Long userId,
                 @Param("type") String type,
                 @Param("status") String status,
                 @Param("appealStatus") String appealStatus);
}
