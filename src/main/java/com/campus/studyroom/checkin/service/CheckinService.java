package com.campus.studyroom.checkin.service;

import com.campus.studyroom.checkin.dto.AppealDTO;
import com.campus.studyroom.checkin.dto.CheckinDTO;
import com.campus.studyroom.checkin.dto.CheckinVO;
import com.campus.studyroom.checkin.dto.CheckoutDTO;
import com.campus.studyroom.checkin.dto.HandleAppealDTO;
import com.campus.studyroom.checkin.dto.ViolationDTO;
import com.campus.studyroom.checkin.dto.ViolationQueryDTO;
import com.campus.studyroom.checkin.vo.CheckinQrVO;
import com.campus.studyroom.checkin.vo.ViolationVO;
import com.campus.studyroom.support.PageVO;

import java.util.List;

/**
 * 签到与现场使用模块（D同学）。
 */
public interface CheckinService {

    /** 生成一次性签到凭证 + 二维码（不暴露预约 ID） */
    CheckinQrVO generateToken(Long userId, Long reservationId, boolean staff);

    /** 到场签到：校验预约人、时间窗、凭证状态，并原子消费 token 防重放 */
    CheckinVO checkin(Long userId, CheckinDTO dto, boolean staff);

    /** 离场签退：回填实际在场时长，超时自动记违规 */
    CheckinVO checkout(Long userId, CheckoutDTO dto, boolean staff);

    /** 我的签到记录 */
    List<CheckinVO> listMyRecords(Long userId);

    /** 违规记录分页（普通用户强制只看自己） */
    PageVO<ViolationVO> listViolations(Long currentUserId, boolean staff, ViolationQueryDTO query);

    /** 人工登记违规（运营 / 核验人员） */
    void recordViolation(ViolationDTO dto);

    /** 提交申诉 */
    void appeal(Long userId, Long violationId, AppealDTO dto);

    /** 处理申诉（运营 / 核验人员），通过则撤销违规 */
    void handleAppeal(Long staffId, Long violationId, HandleAppealDTO dto);

    /** 定时扫描：爽约未签到、超时未签退，返回本次新增违规条数 */
    int scanViolations();
}
