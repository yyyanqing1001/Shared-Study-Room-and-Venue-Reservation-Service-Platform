package com.campus.studyroom.tool;

import org.springframework.stereotype.Component;

/**
 * AI 可调用工具（C同学负责）
 * TODO: 引入 Spring AI 后，在方法上添加 @Tool 注解并注入对应 Service。
 */
@Component
public class StudyRoomTools {

    public String queryAvailableSlots(Long venueId, String date) {
        return "TODO: 查询可预约时段";
    }

    public String queryReservation(String reservationNo) {
        return "TODO: 查询预约状态";
    }

    public String queryOrder(String orderNo) {
        return "TODO: 查询订单状态";
    }
}
