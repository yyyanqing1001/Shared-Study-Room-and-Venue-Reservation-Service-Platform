package com.campus.studyroom.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单表数据访问（B同学负责）。
 * 注意：order 是 SQL 保留字，实体已用 @TableName("orders") 映射到 orders 表。
 * 继承 BaseMapper 后自动获得 insert/updateById/selectById/selectOne 等 CRUD 方法。
 * 维护：ljy
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {
}
