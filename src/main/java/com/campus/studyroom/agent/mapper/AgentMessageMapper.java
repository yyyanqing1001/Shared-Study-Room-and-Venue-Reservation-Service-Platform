package com.campus.studyroom.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.agent.entity.AgentMessage;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 会话消息数据访问（C同学负责）。
 */
@Mapper
public interface AgentMessageMapper extends BaseMapper<AgentMessage> {
}
