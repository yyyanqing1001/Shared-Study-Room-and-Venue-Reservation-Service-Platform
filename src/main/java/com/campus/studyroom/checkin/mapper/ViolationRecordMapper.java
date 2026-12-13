package com.campus.studyroom.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.checkin.entity.ViolationRecord;
import com.campus.studyroom.checkin.vo.ViolationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 违规记录与申诉。
 * <p>
 * 统一表列名是 violation_type / description / created_at，接口里用别名映射成
 * type / reason / createTime，前端 VO 字段保持不变。
 * 表里没有 reservation_no，用预约 ID 派生「R000001」给前端展示。
 */
@Mapper
public interface ViolationRecordMapper extends BaseMapper<ViolationRecord> {

    @Select("""
            <script>
            SELECT vr.id, vr.user_id AS userId, vr.reservation_id AS reservationId,
                   vr.violation_type AS type, vr.description AS reason, vr.penalty, vr.status,
                   vr.appeal_status AS appealStatus, vr.appeal_reason AS appealReason,
                   vr.appeal_time AS appealTime, vr.appeal_handle_remark AS appealHandleRemark,
                   vr.appeal_handler_id AS appealHandleBy,
                   vr.appeal_handle_time AS appealHandleTime, vr.occur_time AS occurTime,
                   vr.created_at AS createTime,
                   CONCAT('R', LPAD(vr.reservation_id, 6, '0')) AS reservationNo,
                   v.name AS venueName, u.username AS username
            FROM violation_records vr
            LEFT JOIN reservations r ON r.id = vr.reservation_id
            LEFT JOIN venues v ON v.id = r.venue_id
            LEFT JOIN users u ON u.id = vr.user_id
            WHERE 1 = 1
            <if test="userId != null"> AND vr.user_id = #{userId} </if>
            <if test="type != null and type != ''"> AND vr.violation_type = #{type} </if>
            <if test="status != null and status != ''"> AND vr.status = #{status} </if>
            <if test="appealStatus != null and appealStatus != ''"> AND vr.appeal_status = #{appealStatus} </if>
            ORDER BY vr.created_at DESC, vr.id DESC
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
            <if test="type != null and type != ''"> AND vr.violation_type = #{type} </if>
            <if test="status != null and status != ''"> AND vr.status = #{status} </if>
            <if test="appealStatus != null and appealStatus != ''"> AND vr.appeal_status = #{appealStatus} </if>
            </script>
            """)
    long countVo(@Param("userId") Long userId,
                 @Param("type") String type,
                 @Param("status") String status,
                 @Param("appealStatus") String appealStatus);

    /** 同一预约同类型只记一次（表上另有唯一索引兜底并发） */
    @Select("SELECT COUNT(*) FROM violation_records "
            + "WHERE reservation_id = #{reservationId} AND violation_type = #{type}")
    long countByReservationAndType(@Param("reservationId") Long reservationId, @Param("type") String type);
}
