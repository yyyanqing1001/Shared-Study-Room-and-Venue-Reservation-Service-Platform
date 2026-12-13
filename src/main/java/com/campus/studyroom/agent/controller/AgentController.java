package com.campus.studyroom.agent.controller;

import com.campus.studyroom.agent.dto.ChatDTO;
import com.campus.studyroom.agent.service.AgentService;
import com.campus.studyroom.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @PostMapping("/chat")
    public Result<?> chat(@Valid @RequestBody ChatDTO dto) {
        // TODO: 从登录态获取当前用户 id
        return Result.ok(agentService.chat(1L, dto));
    }

    @GetMapping("/conversations")
    public Result<?> conversations() {
        return Result.ok(agentService.listConversations(1L));
    }
}
