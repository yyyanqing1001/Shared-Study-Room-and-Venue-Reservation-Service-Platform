package com.campus.studyroom.agent.controller;

import com.campus.studyroom.agent.dto.ChatDTO;
import com.campus.studyroom.agent.dto.ChatVO;
import com.campus.studyroom.agent.service.AgentService;
import com.campus.studyroom.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    // 普通对话接口
    @PostMapping("/chat")
    public Result<ChatVO> chat(@Valid @RequestBody ChatDTO dto) {
        // TODO: 从登录态获取当前用户 id
        return Result.ok(agentService.chat(1L, dto));
    }

    // 流式对话接口（前端用 EventSource / fetch 读取 SSE）
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@Valid @RequestBody ChatDTO dto) {
        return agentService.chatStream(dto.getMessage(), dto.getSessionId());
    }

    // 会话列表接口
    @GetMapping("/conversations")
    public Result<?> conversations() {
        // TODO: 从登录态获取当前用户 id
        return Result.ok(agentService.listConversations(1L));
    }
}