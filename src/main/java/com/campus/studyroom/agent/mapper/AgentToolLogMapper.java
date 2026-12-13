package com.campus.studyroom.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.agent.entity.AgentToolLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 工具调用日志数据访问（C同学负责）。
 */
@Mapper
public interface AgentToolLogMapper extends BaseMapper<AgentToolLog> {
}
