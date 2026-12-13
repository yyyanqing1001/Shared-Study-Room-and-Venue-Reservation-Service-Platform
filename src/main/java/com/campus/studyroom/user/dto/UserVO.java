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
}
