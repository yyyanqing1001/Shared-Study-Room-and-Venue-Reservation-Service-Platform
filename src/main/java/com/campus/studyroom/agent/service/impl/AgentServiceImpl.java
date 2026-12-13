package com.campus.studyroom.agent.service.impl;

import com.campus.studyroom.agent.dto.ChatDTO;
import com.campus.studyroom.agent.dto.ChatVO;
import com.campus.studyroom.agent.service.AgentService;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.tool.StudyRoomTools;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.UUID;

/**
 * TODO: 维护会话上下文，记录 AgentMessage 与 AgentToolLog。
 */
@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements AgentService {

    private final ChatClient chatClient;
    private final StudyRoomTools studyRoomTools;

    @Override
    public ChatVO chat(Long userId, ChatDTO dto) {
        String reply = chatClient.prompt()
                .user(dto.getMessage())
                .tools(studyRoomTools)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId(dto.getSessionId())))
                .call()
                .content();

        ChatVO vo = new ChatVO();
        vo.setReply(reply);
        return vo;
    }

    @Override
    public Flux<String> chatStream(String userMessage, String sessionId) {
        return chatClient.prompt()
                .user(userMessage)
                .tools(studyRoomTools)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId(sessionId)))
                .stream()
                .content();
    }

    @Override
    public List<?> listConversations(Long userId) {
        throw new BizException("会话列表逻辑待实现");
    }

    private String conversationId(String sessionId) {
        return sessionId == null || sessionId.isBlank() ? UUID.randomUUID().toString() : sessionId;
    }
}