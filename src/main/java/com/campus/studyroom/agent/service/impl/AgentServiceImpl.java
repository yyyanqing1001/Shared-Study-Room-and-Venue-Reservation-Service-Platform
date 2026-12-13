package com.campus.studyroom.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.studyroom.agent.dto.ChatDTO;
import com.campus.studyroom.agent.dto.ChatVO;
import com.campus.studyroom.agent.entity.AgentConversation;
import com.campus.studyroom.agent.entity.AgentMessage;
import com.campus.studyroom.agent.entity.AgentToolLog;
import com.campus.studyroom.agent.mapper.AgentConversationMapper;
import com.campus.studyroom.agent.mapper.AgentMessageMapper;
import com.campus.studyroom.agent.mapper.AgentToolLogMapper;
import com.campus.studyroom.agent.service.AgentService;
import com.campus.studyroom.agent.support.AgentContext;
import com.campus.studyroom.tool.StudyRoomTools;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AI 助手实现（C同学负责）。
 *
 * 一次对话做四件事：
 * 1. 找到/新建会话（agent_conversations）
 * 2. 用户消息入库（agent_messages）
 * 3. 交给 Spring AI 的 ChatClient，工具由 @Tool 自动回调真实业务服务
 * 4. 助手回复与工具调用记录入库（agent_messages / agent_tool_logs）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements AgentService {

    private final ChatClient chatClient;
    private final StudyRoomTools studyRoomTools;
    private final AgentConversationMapper conversationMapper;
    private final AgentMessageMapper messageMapper;
    private final AgentToolLogMapper toolLogMapper;

    @Override
    public ChatVO chat(Long userId, ChatDTO dto) {
        AgentConversation conversation = resolveConversation(userId, dto);
        saveMessage(conversation.getId(), "user", dto.getMessage());

        String reply;
        List<AgentContext.ToolCall> calls;
        AgentContext.begin(userId, conversation.getId());
        try {
            reply = chatClient.prompt()
                    .user(dto.getMessage())
                    .tools(studyRoomTools)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID,
                            String.valueOf(conversation.getId())))
                    .call()
                    .content();
        } catch (Exception e) {
            log.warn("AI 调用失败：{}", e.getMessage());
            reply = "AI 服务暂时不可用，请稍后再试（" + e.getMessage() + "）。";
        } finally {
            calls = AgentContext.drainCalls();
            AgentContext.clear();
        }

        if (reply == null || reply.isBlank()) {
            reply = "抱歉，我没有组织出可用的回答，请换个说法再试一次。";
        }
        saveMessage(conversation.getId(), "assistant", reply);
        saveToolLogs(conversation.getId(), calls);

        ChatVO vo = new ChatVO();
        vo.setConversationId(conversation.getId());
        vo.setReply(reply);
        vo.setUsedTools(calls.isEmpty() ? null
                : calls.stream().map(AgentContext.ToolCall::toolName)
                        .distinct().collect(Collectors.joining(",")));
        return vo;
    }

    @Override
    public Flux<String> chatStream(String userMessage, String sessionId) {
        // 说明：工具调用依赖 ThreadLocal 上下文，逐字流式时回调线程不再是请求线程，
        // 为保证「用户身份 + 工具落库」正确，流式接口按整段返回（前端仍是一次拿到全文）。
        ChatDTO dto = new ChatDTO();
        dto.setSessionId(sessionId);
        dto.setMessage(userMessage);
        Long userId = AgentContext.userId();
        ChatVO vo = chat(userId, dto);
        return Flux.just(vo.getReply());
    }

    @Override
    public List<AgentConversation> listConversations(Long userId) {
        return conversationMapper.selectList(new LambdaQueryWrapper<AgentConversation>()
                .eq(AgentConversation::getUserId, userId)
                .orderByDesc(AgentConversation::getCreateTime));
    }

    // ==================== 内部方法 ====================

    /** sessionId 是数字则复用该会话（校验归属），否则新建 */
    private AgentConversation resolveConversation(Long userId, ChatDTO dto) {
        String sessionId = dto.getSessionId();
        if (sessionId != null && !sessionId.isBlank() && sessionId.chars().allMatch(Character::isDigit)) {
            AgentConversation exists = conversationMapper.selectById(Long.valueOf(sessionId));
            if (exists != null && (userId == null || exists.getUserId().equals(userId))) {
                return exists;
            }
        }
        AgentConversation conversation = new AgentConversation();
        conversation.setUserId(userId == null ? 0L : userId);
        String message = dto.getMessage() == null ? "新对话" : dto.getMessage().trim();
        conversation.setTitle(message.length() > 20 ? message.substring(0, 20) : message);
        conversation.setCreateTime(LocalDateTime.now());
        conversationMapper.insert(conversation);
        return conversation;
    }

    private void saveMessage(Long conversationId, String role, String content) {
        AgentMessage message = new AgentMessage();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);
    }

    private void saveToolLogs(Long conversationId, List<AgentContext.ToolCall> calls) {
        for (AgentContext.ToolCall call : calls) {
            AgentToolLog toolLog = new AgentToolLog();
            toolLog.setConversationId(conversationId);
            toolLog.setToolName(call.toolName());
            toolLog.setParams(call.params());
            toolLog.setResult(call.result());
            toolLog.setStatus("SUCCESS");
            toolLog.setCreateTime(LocalDateTime.now());
            toolLogMapper.insert(toolLog);
        }
    }
}
