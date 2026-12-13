package com.campus.studyroom.agent.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatDTO {

    private Long conversationId;

    @NotBlank(message = "消息不能为空")
    private String message;
}
