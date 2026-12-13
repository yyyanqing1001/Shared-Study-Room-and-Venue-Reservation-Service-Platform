package com.campus.studyroom.reservation.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 创建/修改预约请求对象（B同学负责）。
 * 对应 POST /api/reservations 与 PUT /api/reservations/{id}。
 * 业务规则（时长上限、提前天数、时间先后）在 ReservationServiceImpl 中校验。
 */
@Data
public class CreateReservationDTO {

    /** 场地 id，必填 */
    @NotNull(message = "场地不能为空")
    private Long venueId;

    /** 预约日期，必填，不能早于今天 */
    @NotNull(message = "预约日期不能为空")
    private LocalDate reservationDate;

    /** 开始时间，必填，须早于结束时间 */
    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;

    /** 结束时间，必填，须晚于开始时间 */
    @NotNull(message = "结束时间不能为空")
    private LocalTime endTime;
}
