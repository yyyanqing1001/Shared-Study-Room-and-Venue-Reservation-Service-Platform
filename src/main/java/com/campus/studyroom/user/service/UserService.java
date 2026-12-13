package com.campus.studyroom.user.service;

import com.campus.studyroom.user.dto.LoginDTO;
import com.campus.studyroom.user.dto.RegisterDTO;
import com.campus.studyroom.user.dto.UserVO;

public interface UserService {

    UserVO login(LoginDTO dto);

    void register(RegisterDTO dto);

    UserVO getById(Long id);
}
