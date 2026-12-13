package com.campus.studyroom.agent.service.impl;

import com.campus.studyroom.agent.dto.ChatDTO;
import com.campus.studyroom.agent.dto.ChatVO;
import com.campus.studyroom.agent.service.AgentService;
import com.campus.studyroom.common.BizException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * TODO: 调用 ChatClient，维护会话上下文，记录 AgentMessage 与 AgentToolLog。
 */
@Service
public class AgentServiceImpl implements AgentService {

    @Override
    public ChatVO chat(Long userId, ChatDTO dto) {
        throw new BizException("AI 对话逻辑待实现");
    }

    @Override
    public List<?> listConversations(Long userId) {
        throw new BizException("会话列表逻辑待实现");
    }
}
