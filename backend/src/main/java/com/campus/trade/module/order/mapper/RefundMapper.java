package com.campus.trade.module.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.trade.module.order.entity.Refund;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface RefundMapper extends BaseMapper<Refund> {

    /** 卖家同意 / 48h 自动同意：待处理 -> 已同意，active_flag 置 NULL */
    @Update("UPDATE refund SET status = 1, handler_id = #{handlerId}, result = #{result}, active_flag = NULL, updated_at = NOW() WHERE id = #{id} AND status = 0 AND active_flag = 1")
    int agree(@Param("id") Long id, @Param("handlerId") Long handlerId, @Param("result") String result);

    /** 卖家拒绝：待处理 -> 已拒绝（仍保留 active_flag=1，等待仲裁） */
    @Update("UPDATE refund SET status = 2, reject_reason = #{reason}, handler_id = #{handlerId}, updated_at = NOW() WHERE id = #{id} AND status = 0 AND active_flag = 1")
    int reject(@Param("id") Long id, @Param("handlerId") Long handlerId, @Param("reason") String reason);

    /** 管理员仲裁：已拒绝 -> 仲裁退款(3) / 仲裁驳回(4)，active_flag 置 NULL */
    @Update("UPDATE refund SET status = #{status}, result = #{result}, handler_id = #{handlerId}, active_flag = NULL, updated_at = NOW() WHERE id = #{id} AND status = 2 AND active_flag = 1")
    int arbitrate(@Param("id") Long id, @Param("status") int status, @Param("handlerId") Long handlerId, @Param("result") String result);

    @Select("SELECT id FROM refund WHERE status = 0 AND active_flag = 1 AND created_at < DATE_SUB(NOW(), INTERVAL 48 HOUR) ORDER BY id LIMIT 500")
    List<Long> findAutoAgreeRefundIds();
}
