package com.campus.studyroom.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.agent.entity.AgentConversation;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 会话数据访问（C同学负责）。
 */
@Mapper
public interface AgentConversationMapper extends BaseMapper<AgentConversation> {
}
