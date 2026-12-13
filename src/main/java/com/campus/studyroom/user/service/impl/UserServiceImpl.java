package com.campus.studyroom.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.studyroom.common.BizException;
import com.campus.studyroom.common.ResultCode;
import com.campus.studyroom.common.enums.UserRole;
import com.campus.studyroom.security.JwtUtil;
import com.campus.studyroom.user.dto.LoginDTO;
import com.campus.studyroom.user.dto.RegisterDTO;
import com.campus.studyroom.user.dto.UserVO;
import com.campus.studyroom.user.entity.User;
import com.campus.studyroom.user.mapper.UserMapper;
import com.campus.studyroom.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 用户业务实现（A同学负责）。
 *
 * 登录：查 users 表 → BCrypt 校验 password_hash → 签发 JWT 一并返回；
 * 注册：用户名唯一校验 → BCrypt 加密落库，默认 USER / ACTIVE。
 *
 * 说明：stdyroom.users 没有 real_name、phone 两列，注册时这两个入参暂时不落库，
 * 返回体里的 realName 用用户名兜底（前端只做展示）。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    public UserVO login(LoginDTO dto) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername())
                .last("LIMIT 1"));
        if (user == null || !passwordEncoder.matches(dto.getPassword(),
                user.getPassword() == null ? "" : user.getPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "用户名或密码错误");
        }
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "账号已被禁用，请联系管理员");
        }
        UserVO vo = toVO(user);
        vo.setToken(jwtUtil.generateToken(user.getUsername()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterDTO dto) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException(ResultCode.CONFLICT.getCode(), "用户名已存在");
        }
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(UserRole.USER);
        user.setStatus("ACTIVE");
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);
        userMapper.insert(user);
    }

    @Override
    public UserVO getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        return toVO(user);
    }

    /** 实体转 VO；表里没有 real_name / phone，realName 用用户名兜底 */
    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName() != null && !user.getRealName().isBlank()
                ? user.getRealName() : user.getUsername());
        vo.setPhone(user.getPhone());
        vo.setRole(user.getRole());
        return vo;
    }
}
