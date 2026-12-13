package com.campus.studyroom.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.order.entity.Refund;
import org.apache.ibatis.annotations.Mapper;

/**
 * 退款记录表数据访问（B同学负责）。
 * 退款时写一条记录（refundNo 唯一），保存退款金额、原因、状态和时间，关联订单号 orderNo。
 * 维护：ljy
 */
@Mapper
public interface RefundMapper extends BaseMapper<Refund> {
}
