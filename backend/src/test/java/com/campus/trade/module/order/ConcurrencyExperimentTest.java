package com.campus.trade.module.order;

import com.campus.trade.module.item.entity.Item;
import com.campus.trade.module.item.mapper.ItemMapper;
import com.campus.trade.module.order.dto.OrderCreateRequest;
import com.campus.trade.module.order.mapper.OrderMapper;
import com.campus.trade.module.order.service.OrderService;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.security.LoginUser;
import com.campus.trade.security.UserContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * T3.11 并发实验（spec §14.4 / 12 号文档）：
 * 200 个不同买家线程同时抢同一件在售商品，预期恰好 1 单成功（三层防线：Redis 锁削峰 → 条件 UPDATE 保证正确性 → uk_item_active 兜底）。
 *
 * 需要真实 MySQL 8 + Redis 7；通过环境变量启用（普通 mvn test 会跳过）：
 *   IT_ENABLED=true DB_URL=jdbc:mysql://127.0.0.1:3307/campus_trade?... DB_PASSWORD=123456 mvn -Dtest=ConcurrencyExperimentTest test
 * 注意：测试类/方法不加 @Transactional —— 否则 200 个线程共用同一事务，测不出真实并发。
 */
@EnabledIfEnvironmentVariable(named = "IT_ENABLED", matches = "true")
@SpringBootTest
class ConcurrencyExperimentTest {

    private static final int THREADS = 200;

    @Autowired
    private OrderService orderService;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ItemMapper itemMapper;
    @Autowired
    private OrderMapper orderMapper;

    @Test
    void twoHundredThreadsOnlyOneOrderSucceeds() throws Exception {
        long suffix = System.currentTimeMillis() % 1_000_000L;
        Long sellerId = createCertifiedUser("it_seller_" + suffix);
        Long[] buyerIds = new Long[THREADS];
        for (int i = 0; i < THREADS; i++) {
            buyerIds[i] = createCertifiedUser("it_buyer_" + suffix + "_" + i);
        }
        Long itemId = createOnSaleItem(sellerId, "并发实验商品 " + suffix);

        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch finishGate = new CountDownLatch(THREADS);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        AtomicInteger unexpected = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);

        for (int i = 0; i < THREADS; i++) {
            final long buyerId = buyerIds[i];
            pool.submit(() -> {
                try {
                    startGate.await();
                    LoginUser loginUser = new LoginUser();
                    loginUser.setUserId(buyerId);
                    loginUser.setRole(0);
                    loginUser.setStatus(0);
                    UserContext.set(loginUser);
                    orderService.create(new OrderCreateRequest(itemId));
                    success.incrementAndGet();
                } catch (Exception e) {
                    failed.incrementAndGet();
                    String msg = e.getMessage() == null ? "" : e.getMessage();
                    if (!msg.contains("已被他人下单") && !msg.contains("已下架")) {
                        unexpected.incrementAndGet();
                        System.out.println("UNEXPECTED failure: " + e.getClass().getSimpleName() + " " + msg);
                    }
                } finally {
                    UserContext.clear();
                    finishGate.countDown();
                }
            });
        }

        long begin = System.currentTimeMillis();
        startGate.countDown();
        finishGate.await();
        pool.shutdown();
        long cost = System.currentTimeMillis() - begin;

        System.out.printf("并发实验：耗时 %d ms，成功 %d 单，失败 %d 单%n", cost, success.get(), failed.get());
        assertEquals(1, success.get(), "恰好 1 单成功");
        assertEquals(THREADS - 1, failed.get(), "其余全部失败");
        assertEquals(0, unexpected.get(), "失败原因应全部为已被抢走/已下架");
        assertEquals(1, itemMapper.countActiveOrders(itemId), "数据库仅 1 条进行中订单");
        assertEquals(2, itemMapper.selectById(itemId).getStatus(), "商品已锁定");
    }

    private Long createCertifiedUser(String studentNo) {
        User user = new User();
        user.setStudentNo(studentNo);
        user.setPasswordHash("not-used-in-concurrency-test");
        user.setNickname("IT-" + studentNo.substring(studentNo.length() - 6));
        user.setCampus("东校区");
        user.setCertStatus(2);
        user.setRole(0);
        user.setStatus(0);
        userMapper.insert(user);
        return user.getId();
    }

    private Long createOnSaleItem(Long sellerId, String title) {
        Item item = new Item();
        item.setSellerId(sellerId);
        item.setCategoryId(7L);
        item.setTitle(title);
        item.setDescription("并发实验用商品");
        item.setPrice(new BigDecimal("10.00"));
        item.setItemCondition(9);
        item.setStatus(1);
        item.setViewCount(0);
        item.setFavCount(0);
        item.setVersion(0);
        itemMapper.insert(item);
        return item.getId();
    }
}
