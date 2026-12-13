package com.campus.studyroom.agent.dto;

import lombok.Data;

@Data
public class ChatVO {

    private Long conversationId;
    private String reply;
    private String usedTools;
}
