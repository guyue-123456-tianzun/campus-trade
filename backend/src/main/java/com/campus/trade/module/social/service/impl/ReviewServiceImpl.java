package com.campus.trade.module.social.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.order.entity.Order;
import com.campus.trade.module.order.mapper.OrderMapper;
import com.campus.trade.module.social.dto.ReviewCreateRequest;
import com.campus.trade.module.social.dto.ReviewVO;
import com.campus.trade.module.social.entity.Review;
import com.campus.trade.module.social.mapper.ReviewMapper;
import com.campus.trade.module.social.service.ReviewService;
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
 * 双向评价（spec T5.1）：订单 40 才可评；同一订单每人一次（uk_order_from）；评分不联动信用分（S5 已砍）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final int MAX_TAGS = 5;
    private static final int MAX_TAG_LEN = 20;
    private static final int MAX_IMAGES = 9;

    private final ReviewMapper reviewMapper;
    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO create(Long orderId, ReviewCreateRequest req) {
        Long uid = UserContext.getUserId();
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        boolean isBuyer = order.getBuyerId().equals(uid);
        boolean isSeller = order.getSellerId().equals(uid);
        if (!isBuyer && !isSeller) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅订单参与方可以评价");
        }
        if (order.getStatus() == null || order.getStatus() != 40) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "订单完成后才能评价");
        }
        Long toUserId = isBuyer ? order.getSellerId() : order.getBuyerId();

        Review review = new Review();
        review.setOrderId(orderId);
        review.setFromUserId(uid);
        review.setToUserId(toUserId);
        review.setScore(req.score());
        review.setTags(toJson(normalizeTags(req.tags())));
        String content = req.content() == null ? null : req.content().trim();
        review.setContent(content == null || content.isEmpty() ? null : content);
        review.setImages(normalizeImagesJson(req.images()));
        try {
            reviewMapper.insert(review);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "您已评价过该订单");
        }
        User from = userMapper.selectById(uid);
        return toVO(reviewMapper.selectById(review.getId()), from == null ? null : from.getNickname());
    }

    @Override
    public PageResult<ReviewVO> listByUser(Long userId, long page, long size) {
        if (userId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "userId 不能为空");
        }
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        Page<Review> result = reviewMapper.selectPage(new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<Review>().eq(Review::getToUserId, userId).orderByDesc(Review::getId));
        Set<Long> fromIds = new HashSet<>();
        for (Review r : result.getRecords()) {
            fromIds.add(r.getFromUserId());
        }
        Map<Long, String> nicknames = new HashMap<>();
        if (!fromIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(fromIds)) {
                nicknames.put(u.getId(), u.getNickname());
            }
        }
        List<ReviewVO> list = result.getRecords().stream()
                .map(r -> toVO(r, nicknames.get(r.getFromUserId()))).toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    private ReviewVO toVO(Review r, String fromNickname) {
        return new ReviewVO(r.getId(), r.getOrderId(), r.getFromUserId(), fromNickname, r.getToUserId(),
                r.getScore(), parseList(r.getTags()), r.getContent(), parseList(r.getImages()), r.getCreatedAt());
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null) {
            return null;
        }
        List<String> clean = new ArrayList<>();
        for (String t : tags) {
            if (t == null || t.isBlank()) {
                continue;
            }
            String s = t.trim();
            if (s.length() > MAX_TAG_LEN) {
                throw new BizException(ErrorCode.PARAM_INVALID, "标签最多 " + MAX_TAG_LEN + " 字");
            }
            clean.add(s);
        }
        if (clean.size() > MAX_TAGS) {
            throw new BizException(ErrorCode.PARAM_INVALID, "标签最多 " + MAX_TAGS + " 个");
        }
        return clean.isEmpty() ? null : clean;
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
        return toJson(clean);
    }

    private List<String> parseList(String json) {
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

    private String toJson(List<String> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(list);
        } catch (Exception e) {
            return null;
        }
    }
}
