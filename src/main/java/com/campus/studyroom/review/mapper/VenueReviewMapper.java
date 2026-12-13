package com.campus.studyroom.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.review.dto.ReviewVO;
import com.campus.studyroom.review.entity.VenueReview;
import com.campus.studyroom.review.vo.RatingCountVO;
import com.campus.studyroom.review.vo.ReviewableVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

/**
 * 场地评价。
 * <p>
 * 统一表没有 real_name 列，用户名统一用 u.username；
 * 预约时间在 reservations 里是一个 datetime（start_time），
 * 所以日期取 DATE(start_time)、时段取 TIME(start_time) / TIME(end_time)。
 */
@Mapper
public interface VenueReviewMapper extends BaseMapper<VenueReview> {

    @Select("""
            <script>
            SELECT vr.id, vr.user_id AS userId, vr.venue_id AS venueId,
                   vr.reservation_id AS reservationId, vr.rating, vr.content, vr.images,
                   vr.anonymous, vr.reply, vr.reply_time AS replyTime, vr.created_at AS createTime,
                   u.username AS username, u.username AS realName, v.name AS venueName
            FROM venue_reviews vr
            LEFT JOIN users u ON u.id = vr.user_id
            LEFT JOIN venues v ON v.id = vr.venue_id
            WHERE vr.venue_id = #{venueId}
            <if test="rating != null"> AND vr.rating = #{rating} </if>
            ORDER BY vr.created_at DESC, vr.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ReviewVO> selectVoByVenue(@Param("venueId") Long venueId,
                                   @Param("rating") Integer rating,
                                   @Param("limit") long limit,
                                   @Param("offset") long offset);

    @Select("""
            <script>
            SELECT COUNT(*) FROM venue_reviews WHERE venue_id = #{venueId}
            <if test="rating != null"> AND rating = #{rating} </if>
            </script>
            """)
    long countByVenue(@Param("venueId") Long venueId, @Param("rating") Integer rating);

    @Select("SELECT COUNT(*) FROM venue_reviews WHERE reservation_id = #{reservationId}")
    long countByReservation(@Param("reservationId") Long reservationId);

    /** 待评价：已完成的预约且尚未评价 */
    @Select("""
            SELECT r.id AS reservationId, r.venue_id AS venueId, v.name AS venueName,
                   CAST(r.start_time AS DATE) AS reservationDate,
                   CAST(r.start_time AS TIME) AS startTime, CAST(r.end_time AS TIME) AS endTime,
                   r.amount, r.created_at AS createTime
            FROM reservations r
            LEFT JOIN venues v ON v.id = r.venue_id
            WHERE r.user_id = #{userId}
              AND r.status = 'COMPLETED'
              AND NOT EXISTS (SELECT 1 FROM venue_reviews vr WHERE vr.reservation_id = r.id)
            ORDER BY r.start_time DESC
            """)
    List<ReviewableVO> selectReviewable(@Param("userId") Long userId);

    @Select("SELECT rating, COUNT(*) AS cnt FROM venue_reviews "
            + "WHERE venue_id = #{venueId} GROUP BY rating")
    List<RatingCountVO> selectRatingDistribution(@Param("venueId") Long venueId);

    @Select("SELECT AVG(rating) FROM venue_reviews")
    BigDecimal averageRating();
}
