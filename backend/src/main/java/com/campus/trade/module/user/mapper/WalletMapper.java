package com.campus.trade.module.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.trade.module.user.entity.Wallet;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface WalletMapper extends BaseMapper<Wallet> {

    /**
     * 原子加余额：绝不「先查后改」（spec §9.4）。影响行数 0 说明钱包不存在。
     */
    @Update("UPDATE wallet SET balance = balance + #{amount}, version = version + 1 WHERE user_id = #{userId}")
    int increaseBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    /**
     * 原子扣余额（防超扣）：余额不足时影响行数 0 → 40003（spec §7.2 #2）。绝不「先查余额再改」。
     */
    @Update("UPDATE wallet SET balance = balance - #{amount}, version = version + 1 WHERE user_id = #{userId} AND balance >= #{amount}")
    int decreaseBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    /**
     * 锁定读当前余额：balance_after 必须用当前读拿最新已提交值，不能用事务快照的普通 SELECT（D21）。
     * 必须在 @Transactional 中调用。
     */
    @Select("SELECT balance FROM wallet WHERE user_id = #{userId} FOR UPDATE")
    BigDecimal selectBalanceForUpdate(@Param("userId") Long userId);
}
