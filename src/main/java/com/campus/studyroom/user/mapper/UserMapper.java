package com.campus.studyroom.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表数据访问（A同学负责）。继承 BaseMapper 后获得 CRUD。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
