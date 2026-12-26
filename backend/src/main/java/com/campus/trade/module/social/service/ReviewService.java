package com.campus.trade.module.social.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.social.dto.AdminReportVO;
import com.campus.trade.module.social.dto.ReviewCreateRequest;
import com.campus.trade.module.social.dto.ReviewVO;

public interface ReviewService {

    ReviewVO create(Long orderId, ReviewCreateRequest request);

    PageResult<ReviewVO> listByUser(Long userId, long page, long size);
}
