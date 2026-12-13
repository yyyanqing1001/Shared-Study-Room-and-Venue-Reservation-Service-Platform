package com.campus.studyroom.agent.service;

import com.campus.studyroom.agent.dto.ChatDTO;
import com.campus.studyroom.agent.dto.ChatVO;

import java.util.List;

public interface AgentService {

    ChatVO chat(Long userId, ChatDTO dto);

    List<?> listConversations(Long userId);
}
