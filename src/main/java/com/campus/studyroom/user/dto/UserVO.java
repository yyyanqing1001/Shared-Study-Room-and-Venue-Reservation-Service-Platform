package com.campus.studyroom.user.dto;

import com.campus.studyroom.common.enums.UserRole;
import lombok.Data;

@Data
public class UserVO {

    private Long id;
    private String username;
    private String realName;
    private String phone;
    private UserRole role;

    /** 登录时返回的 JWT，其它接口（如查询资料）为空 */
    private String token;
}
