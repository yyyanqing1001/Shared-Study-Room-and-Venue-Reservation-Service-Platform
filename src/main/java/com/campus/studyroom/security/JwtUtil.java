package com.campus.studyroom.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类（A同学负责）。
 * 签发 / 解析 / 校验 token，密钥与有效期来自 application.yml 的 jwt.secret、jwt.expire。
 */
@Slf4j
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expireMillis;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expire:86400000}") long expireMillis) {
        // HS256 要求密钥不少于 256 bit，配置文件里给的是 56 字符
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireMillis;
    }

    /** 签发 token，subject 存用户名 */
    public String generateToken(String subject) {
        Date now = new Date();
        return Jwts.builder()
                .subject(subject)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMillis))
                .signWith(key)
                .compact();
    }

    /** 解析出 subject（用户名），解析失败返回 null */
    public String parseSubject(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getSubject();
        } catch (Exception e) {
            log.debug("token 解析失败：{}", e.getMessage());
            return null;
        }
    }

    /** 校验签名与有效期 */
    public boolean validate(String token) {
        return parseSubject(token) != null;
    }

    /** 有效期（毫秒） */
    public long getExpireMillis() {
        return expireMillis;
    }
}
