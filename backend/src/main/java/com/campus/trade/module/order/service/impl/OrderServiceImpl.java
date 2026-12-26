package com.campus.trade.module.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.common.enums.OrderStatusEnum;
import com.campus.trade.common.enums.RefundStatusEnum;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.util.OrderNoGenerator;
import com.campus.trade.module.chat.service.ChatService;
import com.campus.trade.module.item.entity.Item;
import com.campus.trade.module.item.mapper.ItemMapper;
import com.campus.trade.module.order.dto.AdminRefundVO;
import com.campus.trade.module.order.dto.OrderCreateRequest;
import com.campus.trade.module.order.dto.OrderDetailVO;
import com.campus.trade.module.order.dto.OrderListVO;
import com.campus.trade.module.order.dto.RefundApplyRequest;
import com.campus.trade.module.order.dto.RefundVO;
import com.campus.trade.module.order.entity.Order;
import com.campus.trade.module.order.entity.Refund;
import com.campus.trade.module.order.mapper.OrderMapper;
import com.campus.trade.module.order.mapper.RefundMapper;
import com.campus.trade.module.order.service.OrderService;
import com.campus.trade.module.social.entity.Review;
import com.campus.trade.module.social.mapper.ReviewMapper;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 交易主链路：所有状态流转 = 带前置状态条件的 UPDATE（CAS）；Redis 锁只削峰，不承担正确性。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final int MAX_PENDING_PAY = 3;
    private static final int PICKUP_FAIL_LIMIT = 5;
    private static final Duration PICKUP_LOCK_TTL = Duration.ofMinutes(10);

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final OrderMapper orderMapper;
    private final RefundMapper refundMapper;
    private final ReviewMapper reviewMapper;
    private final ItemMapper itemMapper;
    private final UserMapper userMapper;
    private final StringRedisTemplate redis;
    private final OrderNoGenerator orderNoGenerator;
    private final ChatService chatService;
    private final SecureRandom random = new SecureRandom();

    // ===================== 下单（抢单三层防线） =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO create(OrderCreateRequest req) {
        Long uid = UserContext.getUserId();
        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        // 防刷：每用户 10 次/分钟（Redis 不可用时降级放行）
        rateLimit("order:create:rate:" + uid, 60, 10, "下单过于频繁，请稍后再试");

        // 同一买家最多 3 笔待付款订单
        if (orderMapper.countPendingPay(uid) >= MAX_PENDING_PAY) {
            throw new BizException(ErrorCode.TOO_MANY_PENDING_ORDERS);
        }

        Item item = itemMapper.selectById(req.itemId());
        if (item == null) {
            throw new BizException(ErrorCode.ITEM_NOT_FOUND);
        }
        if (item.getSellerId().equals(uid)) {
            throw new BizException(ErrorCode.CANNOT_BUY_OWN_ITEM);
        }
        if (item.getStatus() == null || item.getStatus() != 1) {
            throw new BizException(ErrorCode.ITEM_OFF_SHELF);
        }

        // ① Redis SETNX 锁（只削峰；正确性由 ② ③ 保证）
        String lockKey = "item:lock:" + item.getId();
        String lockToken = UUID.randomUUID().toString();
        boolean held = tryLock(lockKey, lockToken);
        if (!held) {
            throw new BizException(ErrorCode.ITEM_LOCKED);
        }
        try {
            // ② 条件更新商品（判断 + 修改在同一条 SQL）
            int locked = itemMapper.lockItem(item.getId());
            if (locked == 0) {
                throw new BizException(ErrorCode.ITEM_LOCKED);
            }
            // ③ uk_item_active(item_id, active_flag) 兜底
            Order order = new Order();
            order.setItemId(item.getId());
            order.setBuyerId(uid);
            order.setSellerId(item.getSellerId());
            order.setAmount(item.getPrice().setScale(2, java.math.RoundingMode.HALF_UP));
            order.setStatus(OrderStatusEnum.PENDING_PAY.getCode());
            order.setActiveFlag(1);
            insertOrderWithNoRetry(order, uid);
            notifySystem(order, order.getSellerId(), "您有一笔新订单（待付款），买家已锁定商品，请关注买家付款进度");
            log.info("创建订单成功 orderId={} orderNo={} itemId={} buyerId={}", order.getId(), order.getOrderNo(), item.getId(), uid);
            return toDetail(orderMapper.selectById(order.getId()), true);
        } finally {
            releaseLock(lockKey, lockToken);
        }
    }

    private void insertOrderWithNoRetry(Order order, Long buyerId) {
        for (int attempt = 0; attempt < 2; attempt++) {
            order.setOrderNo(orderNoGenerator.generate(buyerId));
            try {
                orderMapper.insert(order);
                return;
            } catch (DuplicateKeyException e) {
                String msg = e.getMostSpecificCause() == null ? "" : e.getMostSpecificCause().getMessage();
                if (msg != null && msg.contains("uk_order_no") && attempt == 0) {
                    continue;
                }
                throw new BizException(ErrorCode.ITEM_LOCKED);
            }
        }
        throw new BizException(ErrorCode.SYSTEM_BUSY);
    }

    private boolean tryLock(String key, String token) {
        try {
            return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, token, Duration.ofSeconds(5)));
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过抢单锁: {}", e.getMessage());
            return true;
        }
    }

    private void releaseLock(String key, String token) {
        try {
            redis.execute(UNLOCK_SCRIPT, List.of(key), token);
        } catch (Exception e) {
            log.warn("释放抢单锁失败 key={}: {}", key, e.getMessage());
        }
    }

    // ===================== 支付（状态流转） =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO pay(Long orderId) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(uid)) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅买家可支付");
        }
        // 幂等：已支付（待交付）且买家本人 —— 重复支付直接返回当前订单
        if (order.getStatus() != null && order.getStatus() == 20) {
            return toDetail(order, true);
        }
        if (order.getStatus() == null || order.getStatus() != 10) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int orderAffected = orderMapper.casPay(orderId);
        if (orderAffected == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        Order updated = orderMapper.selectById(orderId);
        notifySystem(updated, updated.getSellerId(), "买家已付款，请尽快生成取货码");
        log.info("订单支付成功 orderNo={} buyerId={} amount={}", updated.getOrderNo(), uid, updated.getAmount());
        return toDetail(updated, true);
    }

    // ===================== 取货码 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO generatePickupCode(Long orderId) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        if (!order.getSellerId().equals(uid)) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅卖家可生成取货码");
        }
        if (order.getStatus() == null || order.getStatus() != 20) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        // 每单每分钟最多 3 次（含重复获取）
        rateLimit("pickup:code:rate:" + orderId, 60, 3, "生成取货码过于频繁，请稍后再试");
        // 幂等：已生成则返回原码
        if (order.getPickupCode() != null) {
            return toDetail(order, false);
        }
        String code = randomPickupCode();
        int affected = orderMapper.setPickupCode(orderId, code);
        if (affected == 0) {
            Order latest = orderMapper.selectById(orderId);
            if (latest != null && latest.getPickupCode() != null) {
                return toDetail(latest, false);
            }
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        notifySystem(order, order.getBuyerId(), "卖家已生成取货码，请与卖家约定时间当面交接");
        log.info("卖家生成取货码 orderId={} sellerId={}", orderId, uid);
        return toDetail(orderMapper.selectById(orderId), false);
    }

    private String randomPickupCode() {
        String code;
        do {
            code = String.format("%06d", random.nextInt(1_000_000));
        } while ("000000".equals(code));
        return code;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO verify(Long orderId, String code) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(uid)) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅买家可核验取货码");
        }
        if (order.getStatus() == null || order.getStatus() != 20) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        if (order.getPickupCode() == null) {
            throw new BizException(ErrorCode.PICKUP_CODE_WRONG, "卖家尚未生成取货码");
        }
        String lockKey = "pickup:lock:" + orderId;
        String failKey = "pickup:fail:" + orderId;
        if (redisKeyExists(lockKey)) {
            throw new BizException(ErrorCode.PICKUP_CODE_LOCKED);
        }
        if (!order.getPickupCode().equals(code.trim())) {
            int fails = recordPickupFail(failKey, lockKey);
            if (fails >= PICKUP_FAIL_LIMIT) {
                throw new BizException(ErrorCode.PICKUP_CODE_LOCKED);
            }
            throw new BizException(ErrorCode.PICKUP_CODE_WRONG);
        }

        int affected = orderMapper.casVerify(orderId);
        if (affected == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        itemMapper.markSold(order.getItemId());
        clearRedisKeys(failKey, lockKey);
        notifySystem(order, order.getSellerId(), "买家已核验取货码，等待买家确认收货");
        return toDetail(orderMapper.selectById(orderId), true);
    }

    private boolean redisKeyExists(String key) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(key));
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过锁定校验: {}", e.getMessage());
            return false;
        }
    }

    private int recordPickupFail(String failKey, String lockKey) {
        try {
            Long count = redis.opsForValue().increment(failKey);
            if (count != null && count == 1) {
                redis.expire(failKey, PICKUP_LOCK_TTL);
            }
            if (count != null && count >= PICKUP_FAIL_LIMIT) {
                redis.opsForValue().set(lockKey, "1", PICKUP_LOCK_TTL);
                redis.delete(failKey);
            }
            return count == null ? 0 : count.intValue();
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过取货码错误计数: {}", e.getMessage());
            return 0;
        }
    }

    private void clearRedisKeys(String... keys) {
        try {
            redis.delete(Arrays.asList(keys));
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过清理键: {}", e.getMessage());
        }
    }

    // ===================== 确认收货（完成订单） =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO confirm(Long orderId) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(uid)) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅买家可确认收货");
        }
        if (order.getStatus() == null || order.getStatus() != 30) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int affected = orderMapper.casConfirm(order.getId());
        if (affected == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        notifySystem(order, order.getSellerId(), "买家已确认收货，订单已完成");
        notifySystem(order, order.getBuyerId(), "订单已完成，快去评价吧");
        log.info("订单完成 orderNo={} sellerId={}", order.getOrderNo(), order.getSellerId());
        return toDetail(orderMapper.selectById(orderId), true);
    }

    // ===================== 取消 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO cancel(Long orderId) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(uid)) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅买家可取消订单");
        }
        if (order.getStatus() == null || order.getStatus() != 10) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int affected = orderMapper.casCancel(order.getId());
        if (affected == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        itemMapper.releaseToOnSale(order.getItemId());
        notifySystem(order, order.getSellerId(), "买家已取消订单，商品已恢复在售");
        return toDetail(orderMapper.selectById(orderId), true);
    }

    // ===================== 退款（申请 / 同意 / 拒绝） =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundVO applyRefund(Long orderId, RefundApplyRequest req) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(uid)) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅买家可申请退款");
        }
        int status = order.getStatus() == null ? 0 : order.getStatus();
        if (status != 20 && status != 30) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "当前订单状态不可申请退款");
        }

        Refund refund = new Refund();
        refund.setOrderId(orderId);
        refund.setApplicantId(uid);
        refund.setFromStatus(status);
        refund.setReason(req.reason().trim());
        refund.setStatus(RefundStatusEnum.PENDING.getCode());
        refund.setActiveFlag(1);
        try {
            refundMapper.insert(refund);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.REFUND_ALREADY_EXISTS);
        }
        int affected = orderMapper.casToRefunding(orderId, status);
        if (affected == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        notifySystem(order, order.getSellerId(), "买家申请退款：" + refund.getReason());
        return toRefundVO(refund);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void agreeRefund(Long orderId) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        if (!order.getSellerId().equals(uid)) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅卖家可处理退款");
        }
        if (order.getStatus() == null || order.getStatus() != 60) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        Refund refund = findPendingRefund(orderId);
        if (refund == null) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int affected = orderMapper.casRefundAgreed(order.getId());
        if (affected == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int r = refundMapper.agree(refund.getId(), uid);
        if (r == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        handleItemAfterRefund(order, refund.getFromStatus());
        notifySystem(order, order.getBuyerId(), "卖家已同意退款");
    }

    private Refund findPendingRefund(Long orderId) {
        List<Refund> list = refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getOrderId, orderId)
                .eq(Refund::getStatus, RefundStatusEnum.PENDING.getCode())
                .eq(Refund::getActiveFlag, 1)
                .orderByDesc(Refund::getId));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 退款成功后商品处置：20 来源回在售（条件释放）；30 来源（已交付）置已下架 */
    private void handleItemAfterRefund(Order order, Integer fromStatus) {
        if (fromStatus != null && fromStatus == 20) {
            itemMapper.releaseToOnSale(order.getItemId());
        } else if (fromStatus != null && fromStatus == 30) {
            itemMapper.markOffShelfAfterRefund(order.getItemId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectRefund(Long orderId) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        if (!order.getSellerId().equals(uid)) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "仅卖家可处理退款");
        }
        if (order.getStatus() == null || order.getStatus() != 60) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        Refund refund = findPendingRefund(orderId);
        if (refund == null) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int r = refundMapper.reject(refund.getId(), uid);
        if (r == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int affected = orderMapper.casRejectRefund(orderId);
        if (affected == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        notifySystem(order, order.getBuyerId(), "卖家拒绝退款，订单进入平台仲裁");
    }

    // ===================== 仲裁（按 refund.from_status 分流） =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void arbitrateRefund(Long refundId, boolean supportBuyer, Long adminId) {
        Refund refund = refundMapper.selectById(refundId);
        if (refund == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "退款单不存在");
        }
        if (refund.getStatus() == null || refund.getStatus() != RefundStatusEnum.REJECTED.getCode()
                || refund.getActiveFlag() == null || refund.getActiveFlag() != 1) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "仅仲裁中的退款单可裁决");
        }
        Order order = requireOrder(refund.getOrderId());
        if (order.getStatus() == null || order.getStatus() != 70) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }

        if (supportBuyer) {
            int affected = orderMapper.casArbitrateRefunded(order.getId());
            if (affected == 0) {
                throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
            }
            int r = refundMapper.arbitrate(refund.getId(), RefundStatusEnum.ARBITRATE_REFUND.getCode(), adminId);
            if (r == 0) {
                throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
            }
            handleItemAfterRefund(order, refund.getFromStatus());
            notifySystem(order, order.getBuyerId(), "仲裁结果：支持买家，订单已退款");
            notifySystem(order, order.getSellerId(), "仲裁结果：支持买家，订单已退款");
        } else if (refund.getFromStatus() != null && refund.getFromStatus() == 20) {
            // 来源 20（未交付）：回到 20
            int affected = orderMapper.casArbitrateBackTo20(order.getId());
            if (affected == 0) {
                throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
            }
            int r = refundMapper.arbitrate(refund.getId(), RefundStatusEnum.ARBITRATE_REJECT.getCode(), adminId);
            if (r == 0) {
                throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
            }
            notifySystem(order, order.getBuyerId(), "仲裁结果：支持卖家，订单恢复到待交付");
        } else {
            // 来源 30（已交付）：回到 30
            int affected = orderMapper.casArbitrateBackTo30(order.getId());
            if (affected == 0) {
                throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
            }
            int r = refundMapper.arbitrate(refund.getId(), RefundStatusEnum.ARBITRATE_REJECT.getCode(), adminId);
            if (r == 0) {
                throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
            }
            notifySystem(order, order.getBuyerId(), "仲裁结果：支持卖家，订单恢复到待确认");
        }
    }

    // ===================== 查询 =====================

    @Override
    public OrderDetailVO detail(Long orderId) {
        Long uid = UserContext.getUserId();
        Order order = requireOrder(orderId);
        boolean isBuyer = order.getBuyerId().equals(uid);
        boolean isSeller = order.getSellerId().equals(uid);
        if (!isBuyer && !isSeller) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "无权查看该订单");
        }
        return toDetail(order, isBuyer);
    }

    @Override
    public OrderDetailVO activeByItem(Long itemId) {
        Long uid = UserContext.getUserId();
        Long orderId = orderMapper.findActiveOrderIdByItem(itemId);
        if (orderId == null) {
            return null;
        }
        Order order = requireOrder(orderId);
        boolean isBuyer = order.getBuyerId().equals(uid);
        boolean isSeller = order.getSellerId().equals(uid);
        if (!isBuyer && !isSeller) {
            throw new BizException(ErrorCode.ORDER_FORBIDDEN, "无权查看该订单");
        }
        return toDetail(order, isBuyer);
    }

    @Override
    public PageResult<OrderListVO> listOrders(Long userId, boolean asBuyer, Integer status, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        if (asBuyer) {
            wrapper.eq(Order::getBuyerId, userId);
        } else {
            wrapper.eq(Order::getSellerId, userId);
        }
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        wrapper.orderByDesc(Order::getId);
        Page<Order> result = orderMapper.selectPage(new Page<>(safePage, safeSize), wrapper);

        Set<Long> counterpartyIds = result.getRecords().stream()
                .map(o -> asBuyer ? o.getSellerId() : o.getBuyerId())
                .collect(Collectors.toSet());
        Map<Long, String> nicknames = new HashMap<>();
        if (!counterpartyIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(counterpartyIds)) {
                nicknames.put(u.getId(), u.getNickname());
            }
        }
        Map<Long, String> titles = itemTitles(result.getRecords());
        List<OrderListVO> list = result.getRecords().stream().map(o -> {
            Long cpId = asBuyer ? o.getSellerId() : o.getBuyerId();
            return new OrderListVO(
                    o.getId(), o.getOrderNo(), o.getItemId(), titles.get(o.getItemId()), o.getAmount(),
                    o.getStatus(), OrderStatusEnum.textOf(o.getStatus()), cpId, nicknames.get(cpId));
        }).toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    @Override
    public PageResult<AdminRefundVO> adminRefunds(Integer status, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<Refund> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Refund::getStatus, status);
        }
        wrapper.orderByDesc(Refund::getId);
        Page<Refund> result = refundMapper.selectPage(new Page<>(safePage, safeSize), wrapper);

        Set<Long> orderIds = result.getRecords().stream().map(Refund::getOrderId).collect(Collectors.toSet());
        Map<Long, Order> orders = new HashMap<>();
        if (!orderIds.isEmpty()) {
            for (Order o : orderMapper.selectBatchIds(orderIds)) {
                orders.put(o.getId(), o);
            }
        }
        Set<Long> userIds = new HashSet<>();
        for (Order o : orders.values()) {
            userIds.add(o.getBuyerId());
            userIds.add(o.getSellerId());
        }
        Map<Long, String> nicknames = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(userIds)) {
                nicknames.put(u.getId(), u.getNickname());
            }
        }
        Map<Long, String> titles = itemTitles(new java.util.ArrayList<>(orders.values()));
        List<AdminRefundVO> list = result.getRecords().stream().map(r -> {
            Order o = orders.get(r.getOrderId());
            return new AdminRefundVO(
                    r.getId(), r.getOrderId(), o == null ? null : o.getOrderNo(),
                    o == null ? null : o.getStatus(), o == null ? null : OrderStatusEnum.textOf(o.getStatus()),
                    o == null ? null : o.getBuyerId(), o == null ? null : nicknames.get(o.getBuyerId()),
                    o == null ? null : o.getSellerId(), o == null ? null : nicknames.get(o.getSellerId()),
                    o == null ? null : titles.get(o.getItemId()), o == null ? null : o.getAmount(),
                    r.getFromStatus(), r.getReason(),
                    r.getStatus(), RefundStatusEnum.textOf(r.getStatus()));
        }).toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    // ===================== 私有辅助 =====================

    private Map<Long, String> itemTitles(List<Order> orders) {
        Set<Long> itemIds = orders.stream().map(Order::getItemId).collect(Collectors.toSet());
        Map<Long, String> titles = new HashMap<>();
        if (!itemIds.isEmpty()) {
            for (Item it : itemMapper.selectBatchIds(itemIds)) {
                titles.put(it.getId(), it.getTitle());
            }
        }
        return titles;
    }

    private Order requireOrder(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private OrderDetailVO toDetail(Order order, boolean viewerIsBuyer) {
        Long viewerId = viewerIsBuyer ? order.getBuyerId() : order.getSellerId();
        boolean reviewed = false;
        if (order.getStatus() != null && order.getStatus() == 40) {
            Long cnt = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                    .eq(Review::getOrderId, order.getId())
                    .eq(Review::getFromUserId, viewerId));
            reviewed = cnt != null && cnt > 0;
        }
        List<String> actions = OrderStatusEnum.allowedActions(order.getStatus(), viewerIsBuyer, reviewed);

        List<Refund> refunds = refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getOrderId, order.getId())
                .orderByDesc(Refund::getId)
                .last("LIMIT 1"));
        RefundVO refundVO = refunds.isEmpty() ? null : toRefundVO(refunds.get(0));

        boolean isPaidState = order.getStatus() != null && order.getStatus() == 20;
        boolean pickupReady = isPaidState && order.getPickupCode() != null;
        // 取货码仅卖家在 20 状态可见；买家侧永远为 null
        String pickupCode = (!viewerIsBuyer && isPaidState) ? order.getPickupCode() : null;
        Item item = itemMapper.selectById(order.getItemId());

        return new OrderDetailVO(
                order.getId(), order.getOrderNo(), order.getStatus(), OrderStatusEnum.textOf(order.getStatus()),
                order.getItemId(), item == null ? null : item.getTitle(), order.getAmount(),
                order.getBuyerId(), order.getSellerId(), viewerIsBuyer ? "BUYER" : "SELLER",
                pickupCode, pickupReady, actions, refundVO);
    }

    private RefundVO toRefundVO(Refund r) {
        return new RefundVO(r.getId(), r.getOrderId(), r.getApplicantId(), r.getFromStatus(), r.getReason(),
                r.getStatus(), RefundStatusEnum.textOf(r.getStatus()), r.getHandlerId());
    }

    /** 订单状态变更系统消息（type=5）；发送失败不影响订单主流程 */
    private void notifySystem(Order order, Long toUserId, String content) {
        try {
            chatService.sendSystemMessage(order.getBuyerId(), order.getSellerId(), order.getItemId(), toUserId, content);
        } catch (Exception e) {
            log.warn("订单系统消息发送失败 orderId={}: {}", order.getId(), e.getMessage());
        }
    }

    private void rateLimit(String key, int windowSeconds, long max, String message) {
        try {
            Long count = redis.opsForValue().increment(key);
            if (count != null && count == 1) {
                redis.expire(key, Duration.ofSeconds(windowSeconds));
            }
            if (count != null && count > max) {
                throw new BizException(ErrorCode.TOO_MANY_REQUESTS, message);
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过频率限制 key={}: {}", key, e.getMessage());
        }
    }
}
