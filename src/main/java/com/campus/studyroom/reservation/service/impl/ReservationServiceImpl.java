package com.campus.studyroom.reservation.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.dto.ReservationVO;
import com.campus.studyroom.reservation.service.ReservationService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * TODO: 校验时段冲突、生成预约单、写 ReservationLog。
 */
@Service
public class ReservationServiceImpl implements ReservationService {

    @Override
    public ReservationVO create(Long userId, CreateReservationDTO dto) {
        throw new BizException("创建预约逻辑待实现");
    }

    @Override
    public void cancel(Long reservationId, Long userId) {
        throw new BizException("取消预约逻辑待实现");
    }

    @Override
    public ReservationVO getById(Long reservationId) {
        throw new BizException("查询预约逻辑待实现");
    }

    @Override
    public List<ReservationVO> listMine(Long userId) {
        throw new BizException("我的预约逻辑待实现");
    }
}
