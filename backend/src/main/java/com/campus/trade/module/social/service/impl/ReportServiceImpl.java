package com.campus.trade.module.social.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.item.entity.Item;
import com.campus.trade.module.item.mapper.ItemMapper;
import com.campus.trade.module.item.service.ItemDetailCacheService;
import com.campus.trade.module.social.dto.AdminReportVO;
import com.campus.trade.module.social.dto.ReportCreateRequest;
import com.campus.trade.module.social.dto.ReportVO;
import com.campus.trade.module.social.entity.Report;
import com.campus.trade.module.social.entity.Review;
import com.campus.trade.module.social.mapper.ReportMapper;
import com.campus.trade.module.social.mapper.ReviewMapper;
import com.campus.trade.module.social.service.ReportService;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.security.UserContext;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 举报（spec T5.2）：同一商品累计 3 个不同用户举报（待处理/成立）→ 自动 status=4, source=2，从列表消失并待管理员复核。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final int AUTO_OFF_SHELF_THRESHOLD = 3;
    private static final int MAX_IMAGES = 9;
    private static final String AUTO_OFF_SHELF_REMARK = "累计 3 个用户举报，系统自动下架，待管理员复核";

    private final ReportMapper reportMapper;
    private final ItemMapper itemMapper;
    private final ReviewMapper reviewMapper;
    private final UserMapper userMapper;
    private final ItemDetailCacheService detailCacheService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReportVO create(ReportCreateRequest req) {
        Long uid = UserContext.getUserId();
        int targetType = req.targetType();
        String targetSummary;
        if (targetType == 1) {
            Item item = itemMapper.selectById(req.targetId());
            if (item == null || item.getStatus() == null || item.getStatus() == 6) {
                throw new BizException(ErrorCode.ITEM_NOT_FOUND);
            }
            if (item.getSellerId().equals(uid)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "不能举报自己的商品");
            }
            if (item.getStatus() == 4 || item.getStatus() == 5) {
                throw new BizException(ErrorCode.PARAM_INVALID, "商品已下架，无需举报");
            }
            targetSummary = item.getTitle();
        } else if (targetType == 2) {
            User target = userMapper.selectById(req.targetId());
            if (target == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "被举报用户不存在");
            }
            if (target.getId().equals(uid)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "不能举报自己");
            }
            targetSummary = target.getNickname();
        } else if (targetType == 3) {
            Review review = reviewMapper.selectById(req.targetId());
            if (review == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "被举报评价不存在");
            }
            String c = review.getContent() == null ? "" : review.getContent();
            targetSummary = c.length() > 30 ? c.substring(0, 30) + "…" : c;
        } else {
            throw new BizException(ErrorCode.PARAM_INVALID, "举报类型不合法");
        }

        String detail = req.detail() == null ? null : req.detail().trim();
        Report report = new Report();
        report.setTargetType(targetType);
        report.setTargetId(req.targetId());
        report.setReporterId(uid);
        report.setReason(req.reason());
        report.setDetail(detail == null || detail.isEmpty() ? null : detail);
        report.setImages(normalizeImagesJson(req.images()));
        report.setStatus(0);
        try {
            reportMapper.insert(report);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "您已举报过该内容");
        }

        // 商品：累计 3 个不同用户举报 → 自动下架（source=2，卖家不可自行重新上架）
        if (targetType == 1) {
            int reporters = reportMapper.countValidItemReporters(req.targetId());
            if (reporters >= AUTO_OFF_SHELF_THRESHOLD) {
                int affected = itemMapper.adminOffShelf(req.targetId(), AUTO_OFF_SHELF_REMARK);
                if (affected > 0) {
                    detailCacheService.evict(req.targetId());
                    log.info("商品 {} 累计 {} 个用户举报，已自动下架", req.targetId(), reporters);
                }
            }
        }
        Report saved = reportMapper.selectById(report.getId());
        return new ReportVO(saved.getId(), saved.getTargetType(), saved.getTargetId(), saved.getReason(),
                saved.getDetail(), parseImages(saved.getImages()), saved.getStatus(), statusText(saved.getStatus()), saved.getCreatedAt());
    }

    @Override
    public PageResult<AdminReportVO> adminList(Integer status, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<Report> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Report::getStatus, status);
        }
        wrapper.orderByDesc(Report::getId);
        Page<Report> result = reportMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<Report> rows = result.getRecords();
        if (rows.isEmpty()) {
            return PageResult.of(List.of(), result.getTotal(), safePage, safeSize);
        }

        Set<Long> reporterIds = new HashSet<>();
        Set<Long> itemIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        Set<Long> reviewIds = new HashSet<>();
        for (Report r : rows) {
            reporterIds.add(r.getReporterId());
            if (r.getTargetType() != null) {
                if (r.getTargetType() == 1) {
                    itemIds.add(r.getTargetId());
                } else if (r.getTargetType() == 2) {
                    userIds.add(r.getTargetId());
                } else if (r.getTargetType() == 3) {
                    reviewIds.add(r.getTargetId());
                }
            }
        }
        Map<Long, String> nicknames = new HashMap<>();
        if (!reporterIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(reporterIds)) {
                nicknames.put(u.getId(), u.getNickname());
            }
        }
        Map<Long, String> itemTitles = new HashMap<>();
        if (!itemIds.isEmpty()) {
            for (Item it : itemMapper.selectBatchIds(itemIds)) {
                itemTitles.put(it.getId(), it.getTitle());
            }
        }
        Map<Long, String> userNicknames = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(userIds)) {
                userNicknames.put(u.getId(), u.getNickname());
            }
        }
        Map<Long, String> reviewSnippets = new HashMap<>();
        if (!reviewIds.isEmpty()) {
            for (Review rv : reviewMapper.selectBatchIds(reviewIds)) {
                String c = rv.getContent() == null ? "" : rv.getContent();
                reviewSnippets.put(rv.getId(), c.length() > 30 ? c.substring(0, 30) + "…" : c);
            }
        }

        List<AdminReportVO> list = rows.stream().map(r -> {
            String targetSummary;
            if (r.getTargetType() == 1) {
                targetSummary = itemTitles.get(r.getTargetId());
            } else if (r.getTargetType() == 2) {
                targetSummary = userNicknames.get(r.getTargetId());
            } else {
                targetSummary = reviewSnippets.get(r.getTargetId());
            }
            return new AdminReportVO(r.getId(), r.getTargetType(), targetTypeText(r.getTargetType()), r.getTargetId(),
                    targetSummary, r.getReporterId(), nicknames.get(r.getReporterId()),
                    r.getReason(), reasonText(r.getReason()), r.getDetail(), parseImages(r.getImages()),
                    r.getStatus(), statusText(r.getStatus()), r.getResult(), r.getCreatedAt());
        }).toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminHandle(Long reportId, boolean valid, String result) {
        Report report = reportMapper.selectById(reportId);
        if (report == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "举报不存在");
        }
        if (report.getStatus() == null || report.getStatus() != 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "仅待处理举报可处理");
        }
        String res = (result == null || result.isBlank()) ? (valid ? "举报成立" : "举报不成立") : result.trim();
        int affected = reportMapper.handle(reportId, valid ? 1 : 2, res);
        if (affected == 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "举报状态已变更，请刷新后重试");
        }
    }

    private String normalizeImagesJson(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        if (images.size() > MAX_IMAGES) {
            throw new BizException(ErrorCode.IMAGE_LIMIT_EXCEEDED);
        }
        List<String> clean = new ArrayList<>();
        for (String raw : images) {
            String url = raw == null ? "" : raw.trim();
            if (url.isEmpty() || url.length() > 255 || !url.startsWith("/files/")) {
                throw new BizException(ErrorCode.PARAM_INVALID, "图片地址不合法");
            }
            clean.add(url);
        }
        try {
            return objectMapper.writeValueAsString(clean);
        } catch (Exception e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "图片数据不合法");
        }
    }

    private List<String> parseImages(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private static String statusText(Integer status) {
        if (status == null) return "";
        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "成立";
            case 2 -> "不成立";
            default -> "未知";
        };
    }

    private static String targetTypeText(Integer type) {
        if (type == null) return "";
        return switch (type) {
            case 1 -> "商品";
            case 2 -> "用户";
            case 3 -> "评价";
            default -> "未知";
        };
    }

    private static String reasonText(Integer reason) {
        if (reason == null) return "";
        return switch (reason) {
            case 1 -> "虚假描述";
            case 2 -> "违禁品";
            case 3 -> "价格欺诈";
            case 4 -> "骚扰";
            case 5 -> "其他";
            default -> "未知";
        };
    }
}
