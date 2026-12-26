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

    @Update("UPDATE item SET view_count = view_count + 1 WHERE id = #{itemId}")
    int increaseViewCount(@Param("itemId") Long itemId);

    @Select("SELECT view_count FROM item WHERE id = #{id}")
    Integer selectViewCount(@Param("id") Long id);

    @Update("UPDATE item SET fav_count = fav_count + 1 WHERE id = #{itemId}")
    int increaseFavCount(@Param("itemId") Long itemId);

    @Update("UPDATE item SET fav_count = GREATEST(fav_count - 1, 0) WHERE id = #{itemId}")
    int decreaseFavCount(@Param("itemId") Long itemId);

    /** 是否存在进行中订单（active_flag=1）——编辑/删除商品前校验 */
    @Select("SELECT COUNT(*) FROM orders WHERE item_id = #{itemId} AND active_flag = 1")
    int countActiveOrders(@Param("itemId") Long itemId);

    @Select("SELECT COUNT(*) FROM item WHERE seller_id = #{sellerId} AND created_at >= CURDATE()")
    int countTodayBySeller(@Param("sellerId") Long sellerId);

    @Select("SELECT COUNT(*) FROM item WHERE seller_id = #{sellerId} AND title = #{title} AND status <> 6 AND created_at >= DATE_SUB(NOW(), INTERVAL 24 HOUR)")
    int countSameTitleIn24h(@Param("sellerId") Long sellerId, @Param("title") String title);

    /** 卖家下架：仅本人在售商品，source=1 */
    @Update("UPDATE item SET status = 4, off_shelf_source = 1 WHERE id = #{id} AND seller_id = #{sellerId} AND status = 1")
    int offShelfBySeller(@Param("id") Long id, @Param("sellerId") Long sellerId);

    /** 重新上架：仅 source IN (1,3) 且 status=4（D26） */
    @Update("UPDATE item SET status = 1, off_shelf_source = NULL WHERE id = #{id} AND seller_id = #{sellerId} AND status = 4 AND off_shelf_source IN (1, 3)")
    int relist(@Param("id") Long id, @Param("sellerId") Long sellerId);

    /** 逻辑删除：status=6 */
    @Update("UPDATE item SET status = 6 WHERE id = #{id} AND seller_id = #{sellerId} AND status IN (0, 1, 4, 5)")
    int logicDelete(@Param("id") Long id, @Param("sellerId") Long sellerId);

    /** 后台审核：仅待审核(0) 可审（0→1 通过 / 0→5 驳回） */
    @Update("UPDATE item SET status = #{status}, audit_remark = #{remark} WHERE id = #{id} AND status = 0")
    int audit(@Param("id") Long id, @Param("status") int status, @Param("remark") String remark);

    /** 管理员强制下架：0/1/2/3 → 4，source=2（订单进行中也可下架，释放时条件更新不会覆盖） */
    @Update("UPDATE item SET status = 4, off_shelf_source = 2, audit_remark = COALESCE(#{remark}, audit_remark) WHERE id = #{id} AND status IN (0, 1, 2, 3)")
    int adminOffShelf(@Param("id") Long id, @Param("remark") String remark);

    // ---------- 交易主链路（T3）使用的条件更新 ----------

    /** 抢单锁货：在售(1) → 已锁定(2)；影响行数 0 → 已被抢走（spec §7.2 #1） */
    @Update("UPDATE item SET status = 2, version = version + 1 WHERE id = #{itemId} AND status = 1")
    int lockItem(@Param("itemId") Long itemId);

    /** 核验取货码成功：已锁定(2) → 已售出(3)（spec §7.2 #6） */
    @Update("UPDATE item SET status = 3 WHERE id = #{itemId} AND status = 2")
    int markSold(@Param("itemId") Long itemId);

    /** 订单结束释放商品：仅当仍处于已锁定(2) 才回到在售(1)（D25：不复活管理员/举报下架的商品） */
    @Update("UPDATE item SET status = 1 WHERE id = #{itemId} AND status = 2")
    int releaseToOnSale(@Param("itemId") Long itemId);

    /** 交付后(30 来源)退款成功：已售出(3) → 已下架(4)，source=3（D7） */
    @Update("UPDATE item SET status = 4, off_shelf_source = 3 WHERE id = #{itemId} AND status = 3")
    int markOffShelfAfterRefund(@Param("itemId") Long itemId);

    // ---------- 封禁联动（T5.3，D23） ----------

    @Select("SELECT id FROM item WHERE seller_id = #{sellerId} AND status = 1")
    List<Long> findOnSaleIdsBySeller(@Param("sellerId") Long sellerId);

    /** 封禁用户时批量下架其在售商品（source=2，卖家不可自行重新上架） */
    @Update("UPDATE item SET status = 4, off_shelf_source = 2, audit_remark = #{remark} WHERE seller_id = #{sellerId} AND status = 1")
    int offShelfAllOnSaleBySeller(@Param("sellerId") Long sellerId, @Param("remark") String remark);
}
