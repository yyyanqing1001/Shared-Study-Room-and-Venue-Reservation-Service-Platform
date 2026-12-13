package com.campus.studyroom.agent.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AgentConversation {

    private Long id;
    private Long userId;
    private String title;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
