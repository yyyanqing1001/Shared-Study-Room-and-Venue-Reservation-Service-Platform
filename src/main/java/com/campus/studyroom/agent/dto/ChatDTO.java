package com.campus.studyroom.agent.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatDTO {
    private String sessionId; // 前端生成或后端返回的会话ID，用于区分不同用户的对话

    @NotBlank(message = "消息不能为空")
    private String message;   // 用户说的话
}