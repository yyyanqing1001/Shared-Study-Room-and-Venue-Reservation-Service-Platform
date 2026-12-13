package com.campus.studyroom.reservation.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.reservation.dto.CreateReservationDTO;
import com.campus.studyroom.reservation.dto.ReservationVO;
import com.campus.studyroom.reservation.service.ReservationService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 预约业务实现（B同学负责）。
 *
 * 需要注入的依赖：
 *   - ReservationMapper、ReservationLogMapper（本模块）
 *   - PriceService（A同学）：calculate(venueId, start, end) 统一计价
 *   - VenueService（A同学）：getById(id) 校验场地是否存在/开放
 *
 * 核心难点：时段冲突检测 + 并发控制，详见 docs/B-预约与订单模块.md §6。
 */
@Service
public class ReservationServiceImpl implements ReservationService {

    @Override
    public ReservationVO create(Long userId, CreateReservationDTO dto) {
        // TODO(B同学) 创建预约，整体加 @Transactional：
        //   1. 校验时间：startTime < endTime；预约日期不早于今天；时长不超过上限
        //   2. 校验场地：venueService.getById(dto.getVenueId()) 非空且可用
        //   3. 冲突检测：查同场地同日期、状态非 CANCELLED/EXPIRED 的预约，
        //      若存在 (已有.startTime < dto.endTime && 已有.endTime > dto.startTime) 则抛
        //      new BizException(ResultCode.RESERVATION_CONFLICT)
        //   4. 计价：priceService.calculate(venueId, 起始 LocalDateTime, 结束 LocalDateTime)
        //   5. 生成预约单：reservationNo 唯一，status=PENDING_PAY，expireTime=当前+N分钟，入库
        //   6. 写 ReservationLog(action=CREATE, from=null, to=PENDING_PAY)
        //   7. 组装 ReservationVO 返回（venueName 由 venueService 查得）
        // 并发：先查后插之间要有 Redis 锁或数据库唯一约束兜底，防止两个用户抢同一时段
        throw new BizException("创建预约逻辑待实现");
    }

    @Override
    public void cancel(Long reservationId, Long userId) {
        // TODO(B同学) 取消预约，整体加 @Transactional：
        //   1. 查预约：不存在抛 NOT_FOUND；校验 reservation.userId == userId，否则 FORBIDDEN
        //   2. 校验状态：仅 PENDING_PAY / PAID 可取消，其余状态拒绝
        //   3. 若已支付(PAID)：按规则计算可退金额，调 orderService.refund 走退款
        //   4. 状态改为 CANCELLED，写 ReservationLog(action=CANCEL, from=原状态, to=CANCELLED)
        throw new BizException("取消预约逻辑待实现");
    }

    @Override
    public ReservationVO getById(Long reservationId) {
        // TODO(B同学) 查询单个预约：mapper.selectById，不存在抛 NOT_FOUND，组装 ReservationVO
        // 注意：此方法会被 D同学的签到模块 和 C同学的 AI 工具 间接使用，签名不要改
        throw new BizException("查询预约逻辑待实现");
    }

    @Override
    public List<ReservationVO> listMine(Long userId) {
        // TODO(B同学) 我的预约：按 user_id 查询并按 create_time 倒序，逐个组装 ReservationVO
        // userId 来自当前登录用户，禁止信任前端传参
        throw new BizException("我的预约逻辑待实现");
    }
}
