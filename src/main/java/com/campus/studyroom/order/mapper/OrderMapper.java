package com.campus.studyroom.order.mapper;

import com.campus.studyroom.order.entity.Order;

/**
 * 订单表数据访问（B同学负责）。
 * MyBatis-Plus 依赖已就绪，下一步：
 *   1. 加 @Mapper 注解并继承 BaseMapper<Order>；
 *   2. 注意：实体类名 Order 是 SQL 保留字，建表/注解要用 orders，
 *      建议给实体加 @TableName("orders")，否则部分数据库会报错；
 *   3. 按订单号查询是高频操作，可对 order_no 建唯一索引。
 */
public interface OrderMapper {
}
