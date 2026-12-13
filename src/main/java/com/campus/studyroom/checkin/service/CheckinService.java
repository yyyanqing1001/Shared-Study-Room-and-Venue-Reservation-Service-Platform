package com.campus.studyroom.checkin.service;

import com.campus.studyroom.checkin.dto.CheckinDTO;
import com.campus.studyroom.checkin.dto.CheckinVO;
import com.campus.studyroom.checkin.dto.ViolationDTO;
import com.campus.studyroom.checkin.entity.CheckinToken;

public interface CheckinService {

    CheckinToken generateToken(Long reservationId);

    CheckinVO checkin(CheckinDTO dto);

    void recordViolation(ViolationDTO dto);
}
