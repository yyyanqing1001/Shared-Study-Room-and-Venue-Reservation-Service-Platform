package com.campus.studyroom.reservation.service;

import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.dto.ReservationVO;

import java.util.List;

public interface ReservationService {

    ReservationVO create(Long userId, CreateReservationDTO dto);

    void cancel(Long reservationId, Long userId);

    ReservationVO getById(Long reservationId);

    List<ReservationVO> listMine(Long userId);
}
