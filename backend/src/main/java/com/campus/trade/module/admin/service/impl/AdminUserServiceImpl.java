package com.campus.trade.module.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.admin.dto.AdminUserVO;
import com.campus.trade.module.admin.service.AdminUserService;
import com.campus.trade.module.chat.session.SessionManager;
import com.campus.trade.module.item.mapper.ItemMapper;
import com.campus.trade.module.item.service.ItemDetailCacheService;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.security.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;

/**
 * 管理后台 · 用户（T5.3）：
 * 封禁即时生效（D23）：同步写 user:status Redis 缓存 + 踢 WS 在线连接 + 下架其在售商品（source=2）。
 * 管理员账号不可被修改状态。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private static final String BAN_OFF_SHELF_REMARK = "用户被封禁，商品已自动下架";

    private final UserMapper userMapper;
    private final ItemMapper itemMapper;
    private final StringRedisTemplate redis;
    private final SessionManager sessionManager;
    private final ItemDetailCacheService detailCacheService;

    @Override
    public PageResult<AdminUserVO> list(String keyword, Integer status, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(q -> q.like(User::getStudentNo, kw).or().like(User::getNickname, kw));
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByAsc(User::getId);
        Page<User> result = userMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<AdminUserVO> list = result.getRecords().stream().map(AdminUserVO::from).toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long operatorId, Long userId, int status, String remark) {
        if (status != 0 && status != 1 && status != 2) {
            throw new BizException(ErrorCode.PARAM_INVALID, "状态不合法");
        }
        User target = userMapper.selectById(userId);
        if (target == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if (target.getRole() != null && target.getRole() == 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能修改管理员账号状态");
        }
        userMapper.update(null, new LambdaUpdateWrapper<User>().eq(User::getId, userId).set(User::getStatus, status));
        syncStatusCache(userId, status);
        if (status == 1) {
            // D23：封禁即时生效 —— 踢掉在线 WS 会话
            sessionManager.kick(userId);
            // 下架其在售商品（source=2，卖家不可自行重新上架）
            List<Long> onSaleIds = itemMapper.findOnSaleIdsBySeller(userId);
            if (!onSaleIds.isEmpty()) {
                itemMapper.offShelfAllOnSaleBySeller(userId, BAN_OFF_SHELF_REMARK);
                for (Long itemId : onSaleIds) {
                    detailCacheService.evict(itemId);
                }
            }
            log.info("管理员 {} 封禁用户 {}（备注：{}）：踢下线并下架 {} 件在售商品", operatorId, userId, remark, onSaleIds.size());
        } else {
            log.info("管理员 {} 将用户 {} 状态改为 {}（备注：{}）", operatorId, userId, status, remark);
        }
    }

    private void syncStatusCache(Long userId, int status) {
        try {
            redis.opsForValue().set(AuthInterceptor.USER_STATUS_KEY_PREFIX + userId, String.valueOf(status), Duration.ofMinutes(5));
        } catch (Exception e) {
            log.warn("Redis 不可用，user:status 缓存未同步 userId={}: {}", userId, e.getMessage());
        }
    }
}
