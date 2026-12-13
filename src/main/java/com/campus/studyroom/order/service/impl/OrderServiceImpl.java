package com.campus.studyroom.order.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.order.dto.OrderVO;
import com.campus.studyroom.order.dto.PayDTO;
import com.campus.studyroom.order.service.OrderService;
import org.springframework.stereotype.Service;

/**
 * 订单业务实现（B同学负责）。
 *
 * 需要注入的依赖：
 *   - OrderMapper、PaymentRecordMapper、RefundMapper（本模块）
 *   - ReservationService / ReservationMapper：支付成功后同步预约状态为 PAID
 *
 * 状态流转详见 docs/B-预约与订单模块.md §5：
 *   订单 PENDING_PAY → PAID → REFUNDING → REFUNDED；PENDING_PAY → CLOSED（超时/取消）
 */
@Service
public class OrderServiceImpl implements OrderService {

    @Override
    public OrderVO createOrder(Long reservationId) {
        // TODO(B同学) 由预约创建订单，整体加 @Transactional：
        //   1. 查预约：不存在抛 NOT_FOUND；校验状态为 PENDING_PAY（未支付才可下单）
        //   2. 金额取预约.amount 快照，生成 orderNo，status=PENDING_PAY，入库
        //   3. 回写 reservation.orderNo
        //   4. 组装 OrderVO 返回（venueName/时段从预约关联的场地查得）
        // 注意：前端流程是 createReservation → 拿 id → createOrder → 跳订单页支付
        throw new BizException("创建订单逻辑待实现");
    }

    @Override
    public OrderVO pay(PayDTO dto) {
        // TODO(B同学) 模拟支付，整体加 @Transactional：
        //   1. 按 dto.orderNo 查订单，不存在抛 NOT_FOUND
        //   2. 幂等：若已是 PAID 直接返回当前订单，不重复写流水
        //   3. 校验状态为 PENDING_PAY，否则抛参数错误
        //   4. 写 PaymentRecord（生成 transactionNo，status=SUCCESS，金额=订单金额）
        //   5. 订单 status=PAID、paidTime=now；同步预约 status=PAID
        throw new BizException("支付逻辑待实现");
    }

    @Override
    public void refund(Long orderId, String reason) {
        // TODO(B同学) 退款，整体加 @Transactional：
        //   1. 查订单：不存在抛 NOT_FOUND；仅 PAID 可退款
        //   2. 按规则计算可退金额（如开始前2小时全退，之后按比例/不退）
        //   3. 写 Refund（生成 refundNo，记录 amount、reason、status）
        //   4. 订单 status → REFUNDING → REFUNDED；关联预约相应回退状态
        throw new BizException("退款逻辑待实现");
    }

    @Override
    public OrderVO getByOrderNo(String orderNo) {
        // TODO(B同学) 按订单号查询：不存在抛 NOT_FOUND，组装 OrderVO 返回
        // 注意：前端订单详情页和 C同学的 AI 工具 queryOrder 都用此方法，签名不要改
        throw new BizException("查询订单逻辑待实现");
    }
}
