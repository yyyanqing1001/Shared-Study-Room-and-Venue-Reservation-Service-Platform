package com.campus.studyroom.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.order.entity.PaymentRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付流水表数据访问（B同学负责）。
 * 每次模拟支付写一条流水（transactionNo 唯一），用于支付幂等校验。
 * 维护：ljy
 */
@Mapper
public interface PaymentRecordMapper extends BaseMapper<PaymentRecord> {
}
