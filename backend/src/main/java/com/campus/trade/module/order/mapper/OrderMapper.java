package com.campus.trade.module.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.trade.module.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 订单 Mapper：所有状态迁移都是「带前置状态条件的 UPDATE」（CAS），影响行数 0 即视为已处理/被抢先。
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("SELECT COUNT(*) FROM orders WHERE buyer_id = #{buyerId} AND status = 10")
    int countPendingPay(@Param("buyerId") Long buyerId);

    /** 支付：10 -> 20 */
    @Update("UPDATE orders SET status = 20 WHERE id = #{id} AND status = 10")
    int casPay(@Param("id") Long id);

    /** 取消：10 -> 90，释放 active_flag */
    @Update("UPDATE orders SET status = 90, active_flag = NULL WHERE id = #{id} AND status = 10")
    int casCancel(@Param("id") Long id);

    /** 核验取货码：20 -> 30 */
    @Update("UPDATE orders SET status = 30 WHERE id = #{id} AND status = 20")
    int casVerify(@Param("id") Long id);

    /** 确认收货：30 -> 40，释放 active_flag */
    @Update("UPDATE orders SET status = 40, active_flag = NULL WHERE id = #{id} AND status = 30")
    int casConfirm(@Param("id") Long id);

    /** 申请退款：20/30 -> 60（按申请前状态 CAS，fromStatus 记录在 refund.from_status） */
    @Update("UPDATE orders SET status = 60 WHERE id = #{id} AND status = #{fromStatus}")
    int casToRefunding(@Param("id") Long id, @Param("fromStatus") Integer fromStatus);

    /** 卖家同意退款：60 -> 80 */
    @Update("UPDATE orders SET status = 80, active_flag = NULL WHERE id = #{id} AND status = 60")
    int casRefundAgreed(@Param("id") Long id);

    /** 卖家拒绝退款：60 -> 70（进入仲裁，refund 仍为进行中） */
    @Update("UPDATE orders SET status = 70 WHERE id = #{id} AND status = 60")
    int casRejectRefund(@Param("id") Long id);

    /** 仲裁支持买家：70 -> 80 */
    @Update("UPDATE orders SET status = 80, active_flag = NULL WHERE id = #{id} AND status = 70")
    int casArbitrateRefunded(@Param("id") Long id);

    /** 仲裁支持卖家（from_status=20）：70 -> 20 */
    @Update("UPDATE orders SET status = 20 WHERE id = #{id} AND status = 70")
    int casArbitrateBackTo20(@Param("id") Long id);

    /** 仲裁支持卖家（from_status=30）：70 -> 30 */
    @Update("UPDATE orders SET status = 30 WHERE id = #{id} AND status = 70")
    int casArbitrateBackTo30(@Param("id") Long id);

    /** 生成取货码（仅当尚未生成，幂等由调用方处理） */
    @Update("UPDATE orders SET pickup_code = #{code} WHERE id = #{id} AND status = 20 AND pickup_code IS NULL")
    int setPickupCode(@Param("id") Long id, @Param("code") String code);

    /** 按商品查询进行中订单 ID（active_flag=1，供商品详情页展示取货码） */
    @Select("SELECT id FROM orders WHERE item_id = #{itemId} AND active_flag = 1 LIMIT 1")
    Long findActiveOrderIdByItem(@Param("itemId") Long itemId);

    /** 看板成交额：已完成订单（status=40）金额之和 */
    @Select("SELECT COALESCE(SUM(amount), 0) FROM orders WHERE status = 40")
    java.math.BigDecimal sumFinishedAmount();
}
