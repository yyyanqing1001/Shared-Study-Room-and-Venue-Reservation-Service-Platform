package com.campus.studyroom.agent.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AgentMessage {

    private Long id;
    private Long conversationId;
    private String role;
    private String content;
    private LocalDateTime createTime;
}
