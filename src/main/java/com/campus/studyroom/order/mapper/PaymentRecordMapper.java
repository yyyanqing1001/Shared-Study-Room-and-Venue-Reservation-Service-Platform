package com.campus.studyroom.order.mapper;

import com.campus.studyroom.order.entity.PaymentRecord;

/**
 * 支付流水表数据访问（B同学负责）。
 * MyBatis-Plus 依赖已就绪，下一步：
 *   1. 加 @Mapper 注解并继承 BaseMapper<PaymentRecord>；
 *   2. 每次模拟支付写一条流水（transactionNo 唯一），用于支付幂等校验：
 *      同一订单若已有 SUCCESS 流水，重复支付应直接返回而不重复入账。
 */
public interface PaymentRecordMapper {
}
