package com.campus.studyroom.user.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.user.dto.LoginDTO;
import com.campus.studyroom.user.dto.RegisterDTO;
import com.campus.studyroom.user.dto.UserVO;
import com.campus.studyroom.user.service.UserService;
import org.springframework.stereotype.Service;

/**
 * TODO: 注入 UserMapper、PasswordEncoder 实现具体逻辑。
 */
@Service
public class UserServiceImpl implements UserService {

    @Override
    public UserVO login(LoginDTO dto) {
        throw new BizException("登录逻辑待实现");
    }

    @Override
    public void register(RegisterDTO dto) {
        throw new BizException("注册逻辑待实现");
    }

    @Override
    public UserVO getById(Long id) {
        throw new BizException("查询用户逻辑待实现");
    }
}
