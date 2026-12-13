package com.campus.studyroom.checkin.service.impl;

import com.campus.studyroom.checkin.dto.CheckinDTO;
import com.campus.studyroom.checkin.dto.CheckinVO;
import com.campus.studyroom.checkin.dto.ViolationDTO;
import com.campus.studyroom.checkin.entity.CheckinToken;
import com.campus.studyroom.checkin.service.CheckinService;
import com.campus.studyroom.common.BizException;
import org.springframework.stereotype.Service;

/**
 * TODO: 生成一次性签到码、校验有效期与状态、记录违约。
 */
@Service
public class CheckinServiceImpl implements CheckinService {

    @Override
    public CheckinToken generateToken(Long reservationId) {
        throw new BizException("生成签到码逻辑待实现");
    }

    @Override
    public CheckinVO checkin(CheckinDTO dto) {
        throw new BizException("签到逻辑待实现");
    }

    @Override
    public void recordViolation(ViolationDTO dto) {
        throw new BizException("违约登记逻辑待实现");
    }
}
