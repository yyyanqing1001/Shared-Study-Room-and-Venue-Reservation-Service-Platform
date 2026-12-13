package com.campus.studyroom.agent.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 对话配置（C同学负责）
 * api-key 通过环境变量 DEEPSEEK_API_KEY 注入，见 application.properties。
 */
@Configuration
public class AgentConfig {

    private static final String SYSTEM_PROMPT = """
            你是一个专业的校园共享自习室管家。
            你的任务是通过调用工具帮助用户查找场地、计算费用并完成预约。
            必须严格遵守以下规则：
            1. 绝对不要编造场地和费用信息，必须调用工具查询。
            2. 在创建预约之前，必须先调用 checkSeatAvailability 检查空位，并调用 calculateBookingFee 告知用户价格，得到用户明确确认后才能调用 createReservation。
            3. 如果工具返回错误（如座位被抢），请如实告知用户，不要假装成功。
            4. 不要回答与自习室预约无关的问题。
            """;

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        // 多轮对话记忆（内存版，重启会丢失；进阶可换成 Redis 版）
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();

        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }
}