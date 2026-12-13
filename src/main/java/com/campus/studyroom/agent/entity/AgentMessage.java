package com.campus.studyroom.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 会话消息（C同学负责）。对应 stdyroom.agent_messages：conversation_id / role / content / created_at。
 */
@Data
@TableName("agent_messages")
public class AgentMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long conversationId;

    /** user / assistant / tool */
    private String role;

    private String content;

    @TableField("created_at")
    private LocalDateTime createTime;
}
