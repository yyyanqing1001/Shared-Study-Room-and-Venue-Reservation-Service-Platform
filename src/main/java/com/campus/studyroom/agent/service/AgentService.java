package com.campus.studyroom.agent.service;

import com.campus.studyroom.agent.dto.ChatDTO;
import com.campus.studyroom.agent.dto.ChatVO;
import reactor.core.publisher.Flux;

import java.util.List;

public interface AgentService {

    /**
     * 普通同步对话
     */
    ChatVO chat(Long userId, ChatDTO dto);

    /**
     * 流式对话（打字机效果）
     */
    Flux<String> chatStream(String userMessage, String sessionId);

    /**
     * 查询用户的会话列表
     */
    List<?> listConversations(Long userId);
}