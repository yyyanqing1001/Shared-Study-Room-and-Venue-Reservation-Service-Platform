package com.campus.studyroom.support;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Collection;

/**
 * 从 Spring Security 上下文解析当前登录用户。
 * <p>
 * 待 JWT 过滤器接入后，这里会自动拿到真实 userId 和角色，业务代码无需改动。
 */
@Component
public class CurrentUserResolver {

    public Long requireUserId() {
        Authentication auth = current();
        Object principal = auth.getPrincipal();
        if (principal instanceof Long id) {
            return id;
        }
        if (principal instanceof UserDetails userDetails) {
            try {
                return Long.valueOf(userDetails.getUsername());
            } catch (NumberFormatException ignored) {
                throw new BizException(ResultCode.UNAUTHORIZED.getCode(), "当前登录用户缺少数字 ID");
            }
        }
        throw new BizException(ResultCode.UNAUTHORIZED.getCode(), "无法识别当前登录用户");
    }

    public boolean isStaffUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return false;
        }
        Collection<? extends GrantedAuthority> authorities = auth.getAuthorities();
        return authorities.stream().map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a.equals("ROLE_OPERATOR") || a.equals("ROLE_CHECKER")
                        || a.equals("OPERATOR") || a.equals("CHECKER") || a.equals("ROLE_ADMIN"));
    }

    public Long requireStaff() {
        if (!isStaffUser()) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "需要运营或核验人员权限");
        }
        return requireUserId();
    }

    private Authentication current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new BizException(ResultCode.UNAUTHORIZED.getCode(), "请先登录");
        }
        return auth;
    }
}
