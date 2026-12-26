package com.campus.trade.module.user.service;

import com.campus.trade.module.user.dto.CertificationCodeResponse;
import com.campus.trade.module.user.dto.CertificationRequest;
import com.campus.trade.module.user.dto.UserVO;

public interface CertificationService {

    CertificationCodeResponse sendCode(Long userId, String email);

    UserVO certify(Long userId, CertificationRequest request);
}
