package com.campus.studyroom.reservation.service;

import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.dto.ReservationVO;

import java.util.List;

/**
 * 预约服务接口（B同学负责）。
 * 签名对外冻结：被 ReservationController、C 同学 AI 工具、D 同学签到模块共同依赖。
 * 修改方法签名前必须同步通知 C、D。
 */
public interface ReservationService {

    ReservationVO create(Long userId, CreateReservationDTO dto);

    void cancel(Long reservationId, Long userId);

    ReservationVO getById(Long reservationId);

    List<ReservationVO> listMine(Long userId);

    /** 修改预约时段（仅待支付状态可改），内部复用冲突检测 */
    ReservationVO update(Long reservationId, Long userId, CreateReservationDTO dto);
}
