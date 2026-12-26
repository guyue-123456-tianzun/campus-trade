package com.campus.trade.module.user.service;

import com.campus.trade.module.user.dto.LoginRequest;
import com.campus.trade.module.user.dto.LoginResponse;
import com.campus.trade.module.user.dto.RegisterRequest;
import com.campus.trade.module.user.dto.UserVO;
import com.campus.trade.security.LoginUser;

public interface AuthService {

    UserVO register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    void logout(LoginUser loginUser);
}
