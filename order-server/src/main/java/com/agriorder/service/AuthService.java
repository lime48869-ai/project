package com.agriorder.service;

import com.agriorder.dto.LoginDTO;
import com.agriorder.dto.RegisterDTO;
import com.agriorder.vo.LoginVO;
import com.agriorder.vo.UserVO;

public interface AuthService {

    LoginVO login(LoginDTO dto);

    UserVO register(RegisterDTO dto);

    UserVO currentUser();
}
