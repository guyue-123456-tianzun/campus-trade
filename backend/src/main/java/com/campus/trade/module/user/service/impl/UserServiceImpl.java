package com.campus.trade.module.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.infra.SensitiveWordService;
import com.campus.trade.module.user.dto.ChangePasswordRequest;
import com.campus.trade.module.user.dto.UpdateProfileRequest;
import com.campus.trade.module.user.dto.UserVO;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.module.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SensitiveWordService sensitiveWordService;

    @Override
    public UserVO getMe(Long userId) {
        return UserVO.from(loadUser(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateProfile(Long userId, UpdateProfileRequest req) {
        loadUser(userId);
        LambdaUpdateWrapper<User> update = new LambdaUpdateWrapper<User>().eq(User::getId, userId);
        boolean changed = false;
        if (StringUtils.hasText(req.nickname())) {
            String nickname = req.nickname().trim();
            if (sensitiveWordService.contains(nickname)) {
                throw new BizException(ErrorCode.SENSITIVE_WORD, "昵称包含敏感词");
            }
            update.set(User::getNickname, nickname);
            changed = true;
        }
        if (req.avatar() != null) {
            update.set(User::getAvatar, req.avatar().trim());
            changed = true;
        }
        if (req.campus() != null) {
            update.set(User::getCampus, req.campus().trim());
            changed = true;
        }
        if (req.college() != null) {
            update.set(User::getCollege, req.college().trim());
            changed = true;
        }
        if (req.phone() != null) {
            update.set(User::getPhone, req.phone().trim());
            changed = true;
        }
        if (changed) {
            userMapper.update(null, update);
        }
        return UserVO.from(loadUser(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = loadUser(userId);
        if (!passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "原密码不正确");
        }
        User update = new User();
        update.setId(userId);
        update.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userMapper.updateById(update);
    }

    private User loadUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }
}
