package com.campus.studyroom.user.entity;

import com.campus.studyroom.common.enums.UserRole;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体
 */
@Data
public class User {

    private Long id;
    private String username;
    private String password;
    private String realName;
    private String phone;
    private UserRole role;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
