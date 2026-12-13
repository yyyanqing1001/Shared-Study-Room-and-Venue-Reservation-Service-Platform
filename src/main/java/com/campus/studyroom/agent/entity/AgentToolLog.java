package com.campus.studyroom.agent.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AgentToolLog {

    private Long id;
    private Long conversationId;
    private String toolName;
    private String params;
    private String result;
    private LocalDateTime createTime;
}
