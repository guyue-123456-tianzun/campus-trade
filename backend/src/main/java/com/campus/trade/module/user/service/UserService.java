package com.campus.trade.module.user.service;

import com.campus.trade.module.user.dto.ChangePasswordRequest;
import com.campus.trade.module.user.dto.UpdateProfileRequest;
import com.campus.trade.module.user.dto.UserVO;

public interface UserService {

    UserVO getMe(Long userId);

    UserVO updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);
}
