package com.campus.studyroom.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 会话（C同学负责）。对应 stdyroom.agent_conversations：user_id / title / created_at。
 */
@Data
@TableName("agent_conversations")
public class AgentConversation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String title;

    @TableField("created_at")
    private LocalDateTime createTime;

    /** 表里没有该列 */
    @TableField(exist = false)
    private LocalDateTime updateTime;
}
