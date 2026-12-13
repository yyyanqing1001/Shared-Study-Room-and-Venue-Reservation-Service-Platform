package com.campus.studyroom.agent.support;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 工具调用的请求上下文（C同学负责）。
 *
 * Spring AI 调用 @Tool 方法时没有请求参数可传，用 ThreadLocal 把「当前用户 / 当前会话」
 * 传进工具方法；同时收集工具调用记录，供 agent_tool_logs 落库。
 */
public final class AgentContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<Long> CONVERSATION_ID = new ThreadLocal<>();
    private static final ThreadLocal<List<ToolCall>> CALLS = new ThreadLocal<>();

    private AgentContext() {
    }

    public static void begin(Long userId, Long conversationId) {
        USER_ID.set(userId);
        CONVERSATION_ID.set(conversationId);
        CALLS.set(new ArrayList<>());
    }

    public static Long userId() {
        return USER_ID.get();
    }

    public static Long conversationId() {
        return CONVERSATION_ID.get();
    }

    public static void record(String toolName, String params, String result) {
        List<ToolCall> calls = CALLS.get();
        if (calls != null) {
            calls.add(new ToolCall(toolName, params, result));
        }
    }

    /** 取出本次调用记录并清空 */
    public static List<ToolCall> drainCalls() {
        List<ToolCall> calls = CALLS.get();
        CALLS.remove();
        return calls == null ? List.of() : calls;
    }

    public static void clear() {
        USER_ID.remove();
        CONVERSATION_ID.remove();
        CALLS.remove();
    }

    /** 一次工具调用 */
    public record ToolCall(String toolName, String params, String result) {
    }
}
