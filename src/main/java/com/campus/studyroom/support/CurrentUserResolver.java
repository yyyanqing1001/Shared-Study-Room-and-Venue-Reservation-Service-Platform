package com.campus.studyroom.support;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 当前登录用户解析（D同学新增）。
 * <p>
 * 说明：JWT 过滤器由 A 同学实现，为避免 D 模块代码反过来依赖未完成的登录模块，
 * 这里按「能拿到什么就用什么」的顺序解析，三者都拿不到才抛 401：
 * <ol>
 *   <li>Spring Security 上下文中的 principal（A 同学接入 JWT 后自动生效，
 *       principal 是用户名或用户 id 都能识别）</li>
 *   <li>请求头 X-User-Id（本地联调 / 单元测试用）</li>
 *   <li>都没有 → 401</li>
 * </ol>
 */
@Component
@RequiredArgsConstructor
public class CurrentUserResolver {

    private static final Set<String> STAFF_ROLES = Set.of("OPERATOR", "CHECKER", "ROLE_OPERATOR", "ROLE_CHECKER");

    private final CrossModuleQuery crossModuleQuery;
    private final HttpServletRequest request;

    /** 取当前用户 id，取不到直接 401 */
    public Long requireUserId() {
        Long userId = resolveUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }

    /** 取当前用户 id，取不到返回 null（用于匿名可访问的接口） */
    public Long resolveUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            String name = auth.getName();
            if (name != null && !name.isBlank() && !"anonymousUser".equals(name)) {
                if (name.chars().allMatch(Character::isDigit)) {
                    return Long.valueOf(name);
                }
                Long id = crossModuleQuery.findUserIdByUsername(name);
                if (id != null) {
                    return id;
                }
            }
        }
        String header = request.getHeader("X-User-Id");
        if (header != null && !header.isBlank() && header.trim().chars().allMatch(Character::isDigit)) {
            return Long.parseLong(header.trim());
        }
        return null;
    }

    /** 运营 / 核验人员专用接口的权限校验，返回操作人 id */
    public Long requireStaff() {
        Long userId = requireUserId();
        if (isStaff()) {
            return userId;
        }
        String role = crossModuleQuery.findUserRole(userId);
        if (role != null && STAFF_ROLES.contains(role)) {
            return userId;
        }
        throw new BizException(ResultCode.FORBIDDEN);
    }

    /** 当前请求是否具备运营 / 核验身份（不看数据库也能判断的情况） */
    public boolean isStaffUser() {
        if (isStaff()) {
            return true;
        }
        Long userId = resolveUserId();
        if (userId == null) {
            return false;
        }
        String role = crossModuleQuery.findUserRole(userId);
        return role != null && STAFF_ROLES.contains(role);
    }

    private boolean isStaff() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(STAFF_ROLES::contains);
    }
}
