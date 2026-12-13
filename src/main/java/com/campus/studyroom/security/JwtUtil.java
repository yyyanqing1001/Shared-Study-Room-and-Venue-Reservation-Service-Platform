package com.campus.studyroom.security;

import org.springframework.stereotype.Component;

/**
 * JWT 工具类（A同学负责）
 * TODO: 引入 jjwt 依赖后实现生成、解析、校验 Token 的逻辑，密钥放配置文件。
 */
@Component
public class JwtUtil {

    public String generateToken(String subject) {
        throw new UnsupportedOperationException("TODO: 接入 JWT 依赖后实现");
    }

    public String parseSubject(String token) {
        throw new UnsupportedOperationException("TODO: 接入 JWT 依赖后实现");
    }

    public boolean validate(String token) {
        throw new UnsupportedOperationException("TODO: 接入 JWT 依赖后实现");
    }
}
