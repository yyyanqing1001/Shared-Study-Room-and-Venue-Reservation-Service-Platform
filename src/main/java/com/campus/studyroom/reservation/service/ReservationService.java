package com.campus.studyroom.reservation.service;

import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.dto.ReservationVO;

import java.util.List;

/**
 * 预约服务接口（B同学负责）。
 * 签名对外冻结：被 ReservationController、C 同学 AI 工具、D 同学签到模块共同依赖。
 * 修改方法签名前必须同步通知 C、D。
 * 维护：ljy
 */
public interface ReservationService {

    /** 创建预约 */
    ReservationVO create(Long userId, CreateReservationDTO dto);

    /** 取消预约（校验归属与状态） */
    void cancel(Long reservationId, Long userId);

    /** 按 id 查询预约详情 */
    ReservationVO getById(Long reservationId);

    /** 查询当前用户的预约列表 */
    List<ReservationVO> listMine(Long userId);

    /** 修改预约时段（仅待支付状态可改），内部复用冲突检测 */
    ReservationVO update(Long reservationId, Long userId, CreateReservationDTO dto);
}
