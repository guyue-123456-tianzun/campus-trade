package com.campus.trade.module.social.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.social.dto.AdminReportVO;
import com.campus.trade.module.social.dto.ReportCreateRequest;
import com.campus.trade.module.social.dto.ReportVO;

public interface ReportService {

    ReportVO create(ReportCreateRequest request);

    PageResult<AdminReportVO> adminList(Integer status, long page, long size);

    void adminHandle(Long reportId, boolean valid, String result);
}
