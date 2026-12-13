package com.campus.studyroom.agent.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * AI 对话配置（C同学负责）
 * TODO: 引入 Spring AI 后在此配置 ChatClient Bean，api-key 放配置文件/环境变量。
 */
@Configuration
public class AgentConfig {

    @Value("${agent.model:deepseek-chat}")
    private String model;

    @Value("${agent.api-key:}")
    private String apiKey;
}
