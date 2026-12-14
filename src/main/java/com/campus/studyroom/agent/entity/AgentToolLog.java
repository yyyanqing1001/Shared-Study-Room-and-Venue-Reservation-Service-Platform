package com.campus.studyroom.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 工具调用日志（C同学负责）。
 * 对应 stdyroom.agent_tool_logs：conversation_id / tool_name / arguments / result / status / created_at。
 * 旧字段 params 映射到 arguments 列。
 */
@Data
@TableName("agent_tool_logs")
public class AgentToolLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long conversationId;

    private String toolName;

    /** 入参 JSON（列名 arguments） */
    @TableField("arguments")
    private String params;

    private String result;

    /** SUCCESS / FAILED */
    private String status;

    @TableField("created_at")
    private LocalDateTime createTime;
}
