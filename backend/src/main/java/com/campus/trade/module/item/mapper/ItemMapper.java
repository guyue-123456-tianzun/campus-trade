package com.campus.trade.module.item.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.module.item.dto.ItemSearchQuery;
import com.campus.trade.module.item.entity.Item;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ItemMapper extends BaseMapper<Item> {

    /**
     * 公开列表/搜索（XML：resources/mapper/ItemMapper.xml）。
     * keywordMode: NONE / FULLTEXT（ngram + 同义词扩展）/ LIKE（单字降级）。
     */
    Page<Item> searchPage(Page<Item> page, @Param("q") ItemSearchQuery q);

    /** 是否存在进行中订单（active_flag=1）——编辑/删除商品前校验 */
    @Select("SELECT COUNT(*) FROM orders WHERE item_id = #{itemId} AND active_flag = 1")
    int countActiveOrders(@Param("itemId") Long itemId);

    /** 卖家下架：仅本人在售商品 */
    @Update("UPDATE item SET status = 4 WHERE id = #{id} AND seller_id = #{sellerId} AND status = 1")
    int offShelfBySeller(@Param("id") Long id, @Param("sellerId") Long sellerId);

    /** 重新上架：仅已下架商品 */
    @Update("UPDATE item SET status = 1 WHERE id = #{id} AND seller_id = #{sellerId} AND status = 4")
    int relist(@Param("id") Long id, @Param("sellerId") Long sellerId);

    /** 逻辑删除：status=6 */
    @Update("UPDATE item SET status = 6 WHERE id = #{id} AND seller_id = #{sellerId} AND status IN (0, 1, 4, 5)")
    int logicDelete(@Param("id") Long id, @Param("sellerId") Long sellerId);

    /** 后台审核：仅待审核(0) 可审（0→1 通过 / 0→5 驳回） */
    @Update("UPDATE item SET status = #{status} WHERE id = #{id} AND status = 0")
    int audit(@Param("id") Long id, @Param("status") int status);

    /** 管理员强制下架：0/1/2/3 → 4 */
    @Update("UPDATE item SET status = 4 WHERE id = #{id} AND status IN (0, 1, 2, 3)")
    int adminOffShelf(@Param("id") Long id);

    // ---------- 交易主链路使用的条件更新 ----------

    /** 抢单锁货：在售(1) → 已锁定(2)；影响行数 0 → 已被抢走 */
    @Update("UPDATE item SET status = 2, version = version + 1 WHERE id = #{itemId} AND status = 1")
    int lockItem(@Param("itemId") Long itemId);

    /** 核验取货码成功：已锁定(2) → 已售出(3) */
    @Update("UPDATE item SET status = 3 WHERE id = #{itemId} AND status = 2")
    int markSold(@Param("itemId") Long itemId);

    /** 订单结束释放商品：仅当仍处于已锁定(2) 才回到在售(1) */
    @Update("UPDATE item SET status = 1 WHERE id = #{itemId} AND status = 2")
    int releaseToOnSale(@Param("itemId") Long itemId);

    /** 交付后退款成功：已售出(3) → 已下架(4) */
    @Update("UPDATE item SET status = 4 WHERE id = #{itemId} AND status = 3")
    int markOffShelfAfterRefund(@Param("itemId") Long itemId);

    // ---------- 封禁联动 ----------

    @Select("SELECT id FROM item WHERE seller_id = #{sellerId} AND status = 1")
    List<Long> findOnSaleIdsBySeller(@Param("sellerId") Long sellerId);

    /** 封禁用户时批量下架其在售商品 */
    @Update("UPDATE item SET status = 4 WHERE seller_id = #{sellerId} AND status = 1")
    int offShelfAllOnSaleBySeller(@Param("sellerId") Long sellerId);
}
