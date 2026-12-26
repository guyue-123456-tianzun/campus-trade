package com.campus.trade.module.social.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.trade.module.social.entity.Report;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ReportMapper extends BaseMapper<Report> {

    /** 同一商品累计的有效举报人数（待处理 + 成立，不同用户）—— 达到 3 自动下架 */
    @Select("SELECT COUNT(DISTINCT reporter_id) FROM report WHERE target_type = 1 AND target_id = #{itemId} AND status IN (0, 1)")
    int countValidItemReporters(@Param("itemId") Long itemId);

    /** 管理员处理举报：仅待处理可处理 */
    @Update("UPDATE report SET status = #{status}, result = #{result}, updated_at = NOW() WHERE id = #{id} AND status = 0")
    int handle(@Param("id") Long id, @Param("status") int status, @Param("result") String result);
}
