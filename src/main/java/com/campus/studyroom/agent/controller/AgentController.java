package com.campus.studyroom.agent.controller;

import com.campus.studyroom.agent.dto.ChatDTO;
import com.campus.studyroom.agent.dto.ChatVO;
import com.campus.studyroom.agent.service.AgentService;
import com.campus.studyroom.common.Result;
import com.campus.studyroom.support.CurrentUserResolver;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * AI 助手接口（C同学负责）。
 * 当前用户从登录态解析，不再写死 1L。
 */
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final CurrentUserResolver currentUser;

    @PostMapping("/chat")
    public Result<ChatVO> chat(@Valid @RequestBody ChatDTO dto) {
        return Result.ok(agentService.chat(currentUser.requireUserId(), dto));
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@Valid @RequestBody ChatDTO dto) {
        currentUser.requireUserId();
        return agentService.chatStream(dto.getMessage(), dto.getSessionId());
    }

    @GetMapping("/conversations")
    public Result<?> conversations() {
        return Result.ok(agentService.listConversations(currentUser.requireUserId()));
    }
}
