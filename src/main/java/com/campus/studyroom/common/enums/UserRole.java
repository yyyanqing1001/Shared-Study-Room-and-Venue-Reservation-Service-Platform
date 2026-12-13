package com.campus.studyroom.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户角色（全员共用）
 */
@Getter
@AllArgsConstructor
public enum UserRole {

    USER("普通用户"),
    OPERATOR("运营人员"),
    CHECKER("审核人员");

    private final String description;
}
