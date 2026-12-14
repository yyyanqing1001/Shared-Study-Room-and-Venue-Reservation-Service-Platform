package com.campus.studyroom.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.campus.studyroom.common.enums.UserRole;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体（A同学负责）。
 * 按 stdyroom.users 真实结构映射：
 * id / username / password_hash / role / status / created_at / updated_at。
 * 表里没有 real_name、phone 两列，这两个字段只做展示用（不落库），登录时用 username 兜底。
 */
@Data
@TableName("users")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** 数据库列名是 password_hash */
    @TableField("password_hash")
    private String password;

    /** 表里没有该列，仅用于返回体 */
    @TableField(exist = false)
    private String realName;

    /** 表里没有该列，仅用于返回体 */
    @TableField(exist = false)
    private String phone;

    private UserRole role;

    /** ACTIVE / DISABLED */
    private String status;

    @TableField("created_at")
    private LocalDateTime createTime;

    @TableField("updated_at")
    private LocalDateTime updateTime;
}
