package com.campus.trade.module.item.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.common.enums.ItemStatusEnum;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.PageResult;
import com.campus.trade.infra.SensitiveWordService;
import com.campus.trade.module.item.converter.ItemConverter;
import com.campus.trade.module.item.dto.AdminItemVO;
import com.campus.trade.module.item.dto.ItemDetailVO;
import com.campus.trade.module.item.dto.ItemListVO;
import com.campus.trade.module.item.dto.ItemSaveRequest;
import com.campus.trade.module.item.dto.ItemSearchQuery;
import com.campus.trade.module.item.dto.MyItemVO;
import com.campus.trade.module.item.entity.Category;
import com.campus.trade.module.item.entity.Favorite;
import com.campus.trade.module.item.entity.Item;
import com.campus.trade.module.item.entity.ItemImage;
import com.campus.trade.module.item.mapper.CategoryMapper;
import com.campus.trade.module.item.mapper.FavoriteMapper;
import com.campus.trade.module.item.mapper.ItemImageMapper;
import com.campus.trade.module.item.mapper.ItemMapper;
import com.campus.trade.module.item.service.ItemDetailCacheService;
import com.campus.trade.module.item.service.ItemService;
import com.campus.trade.module.item.service.ItemViewService;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.security.LoginUser;
import com.campus.trade.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品域（spec §8 / §16.1）：
 * - 公开列表/搜索：ngram 全文索引 + 同义词扩展 + 单字 LIKE 降级 + 高亮区间（D11）；
 * - 详情：Cache Aside 10 分钟 + 异步浏览量 + IP 10 分钟去重；
 * - 发布/编辑/下架/relist/删除：状态条件更新 + 敏感词 + 每日/重复标题限制；
 * - 后台审核与强制下架。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ItemServiceImpl implements ItemService {

    private static final Set<String> ALLOWED_SORTS = Set.of("latest", "price_asc", "price_desc", "hot");
    private static final Map<String, String> SYNONYMS = Map.of(
            "高数", "高等数学",
            "线代", "线性代数",
            "概统", "概率论",
            "大物", "大学物理",
            "408", "数据结构 计算机",
            "四级", "四六级",
            "六级", "四六级"
    );
    private static final int MAX_IMAGES = 9;
    private static final int DAILY_PUBLISH_LIMIT = 10;

    private final ItemMapper itemMapper;
    private final ItemImageMapper itemImageMapper;
    private final CategoryMapper categoryMapper;
    private final FavoriteMapper favoriteMapper;
    private final UserMapper userMapper;
    private final SensitiveWordService sensitiveWordService;
    private final StringRedisTemplate redis;
    private final ItemDetailCacheService detailCacheService;
    private final ItemViewService itemViewService;

    @Value("${app.item.audit-enabled:true}")
    private boolean auditEnabled;

    // ===================== 公开列表 / 搜索 =====================

    @Override
    public PageResult<ItemListVO> page(String keyword, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice,
                                       String sort, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);

        String sortParam = sort == null ? "" : sort.trim();
        if (!sortParam.isEmpty() && !ALLOWED_SORTS.contains(sortParam)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不支持的排序方式");
        }
        if (sortParam.isEmpty()) {
            sortParam = "latest";
        }
        if (minPrice != null && minPrice.signum() < 0 || maxPrice != null && maxPrice.signum() < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "价格不能为负");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "价格区间不合法");
        }

        ItemSearchQuery q = new ItemSearchQuery();
        q.setKeywordMode("NONE");

        String kw = keyword == null ? "" : keyword.trim();
        List<String> terms = new ArrayList<>();
        if (!kw.isEmpty()) {
            terms.add(kw);
            String syn = SYNONYMS.get(kw);
            if (syn != null) {
                terms.addAll(Arrays.asList(syn.split("\\s+")));
            }
            if (kw.length() < 2) {
                // 单字 / 超短词：ngram token_size=2 命中不了，降级 LIKE
                q.setKeywordMode("LIKE");
                q.setLikeKeyword(kw);
            } else {
                q.setKeywordMode("FULLTEXT");
                q.setFulltextQuery(syn == null ? kw : kw + " " + syn);
                if ("latest".equals(sortParam)) {
                    sortParam = "relevance";
                }
            }
        }

        if (categoryId != null) {
            List<Long> ids = new ArrayList<>();
            ids.add(categoryId);
            List<Category> children = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                    .eq(Category::getParentId, categoryId)
                    .eq(Category::getStatus, 1));
            children.forEach(c -> ids.add(c.getId()));
            q.setCategoryIds(ids);
        }
        q.setMinPrice(minPrice);
        q.setMaxPrice(maxPrice);
        q.setSort(sortParam);

        Page<Item> result = itemMapper.searchPage(new Page<>(safePage, safeSize), q);
        List<Item> records = result.getRecords();
        Set<Long> favoritedIds = favoritedItemIds(records.stream().map(Item::getId).toList());
        List<ItemListVO> list = records.stream()
                .map(it -> ItemConverter.toListVO(it, terms, favoritedIds.contains(it.getId())))
                .toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    // ===================== 详情 =====================

    @Override
    public ItemDetailVO detail(Long id, String clientIp) {
        ItemDetailVO vo = loadDetailBase(id);
        int status = vo.getStatus() == null ? 0 : vo.getStatus();
        if (status == ItemStatusEnum.DELETED.getCode()) {
            throw new BizException(ErrorCode.ITEM_NOT_FOUND);
        }
        LoginUser current = UserContext.get();
        boolean owner = current != null && current.getUserId().equals(vo.getSellerId());
        boolean admin = current != null && current.isAdmin();
        // 待审核 / 已下架 / 驳回：仅卖家本人与管理员可见；在售 / 已锁定 / 已售出公开可见
        if ((status == 0 || status == 4 || status == 5) && !owner && !admin) {
            throw new BizException(ErrorCode.ITEM_OFF_SHELF);
        }

        recordView(id, clientIp);
        Integer liveViews = itemMapper.selectViewCount(id);
        if (liveViews != null) {
            vo.setViewCount(liveViews);
        }
        vo.setFavorited(current != null && favoriteExists(current.getUserId(), id));
        return vo;
    }

    private ItemDetailVO loadDetailBase(Long id) {
        ItemDetailVO cached = detailCacheService.get(id);
        if (cached != null) {
            return cached;
        }
        Item item = itemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.ITEM_NOT_FOUND);
        }
        User seller = userMapper.selectById(item.getSellerId());
        Category category = categoryMapper.selectById(item.getCategoryId());
        List<ItemImage> images = itemImageMapper.selectList(new LambdaQueryWrapper<ItemImage>()
                .eq(ItemImage::getItemId, id)
                .orderByAsc(ItemImage::getSort)
                .orderByAsc(ItemImage::getId));

        ItemDetailVO vo = new ItemDetailVO();
        vo.setId(item.getId());
        vo.setSellerId(item.getSellerId());
        if (seller != null) {
            vo.setSellerNickname(seller.getNickname());
            vo.setSellerAvatar(seller.getAvatar());
            vo.setSellerCertStatus(seller.getCertStatus());
        }
        vo.setCategoryId(item.getCategoryId());
        vo.setCategoryName(category == null ? null : category.getName());
        vo.setTitle(item.getTitle());
        vo.setDescription(item.getDescription());
        vo.setPrice(item.getPrice());
        vo.setOriginalPrice(item.getOriginalPrice());
        vo.setItemCondition(item.getItemCondition());
        vo.setCoverUrl(item.getCoverUrl());
        vo.setImages(images.stream().map(ItemImage::getUrl).toList());
        vo.setStatus(item.getStatus());
        vo.setStatusText(ItemStatusEnum.textOf(item.getStatus()));
        vo.setViewCount(item.getViewCount());
        vo.setFavCount(item.getFavCount());
        vo.setFavorited(false);
        vo.setCreatedAt(item.getCreatedAt());
        vo.setUpdatedAt(item.getUpdatedAt());
        detailCacheService.put(id, vo);
        return vo;
    }

    private void recordView(Long itemId, String clientIp) {
        boolean first;
        try {
            String ip = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp;
            first = Boolean.TRUE.equals(redis.opsForValue().setIfAbsent("view:ip:" + itemId + ":" + ip, "1", Duration.ofMinutes(10)));
        } catch (Exception e) {
            log.warn("Redis 不可用，浏览量去重降级为直接计数: {}", e.getMessage());
            first = true;
        }
        if (first) {
            itemViewService.incrementViewCount(itemId);
        }
    }

    // ===================== 发布 / 编辑 / 状态操作 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publish(ItemSaveRequest req) {
        Long uid = UserContext.getUserId();
        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (user.getCertStatus() == null || user.getCertStatus() != 2) {
            throw new BizException(ErrorCode.NOT_CERTIFIED);
        }
        if (user.getStatus() != null && user.getStatus() == 2) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被限制发布");
        }

        String title = req.title().trim();
        String description = req.description() == null ? "" : req.description().trim();
        checkSensitive(title + "\n" + description);
        List<String> images = normalizeImages(req.images());
        validateCategory(req.categoryId());

        if (itemMapper.countTodayBySeller(uid) >= DAILY_PUBLISH_LIMIT) {
            throw new BizException(ErrorCode.PUBLISH_RATE_LIMITED, "今日发布数量已达上限（10 条）");
        }
        if (itemMapper.countSameTitleIn24h(uid, title) > 0) {
            throw new BizException(ErrorCode.PUBLISH_RATE_LIMITED, "相同标题 24 小时内不可重复发布");
        }

        Item item = new Item();
        item.setSellerId(uid);
        item.setCategoryId(req.categoryId());
        item.setTitle(title);
        item.setDescription(description);
        item.setPrice(req.price().setScale(2, RoundingMode.HALF_UP));
        item.setOriginalPrice(req.originalPrice() == null ? null : req.originalPrice().setScale(2, RoundingMode.HALF_UP));
        item.setItemCondition(req.itemCondition());
        item.setCoverUrl(images.isEmpty() ? null : images.get(0));
        item.setStatus(auditEnabled ? ItemStatusEnum.PENDING_AUDIT.getCode() : ItemStatusEnum.ON_SALE.getCode());
        item.setViewCount(0);
        item.setFavCount(0);
        item.setVersion(0);
        itemMapper.insert(item);
        saveImages(item.getId(), images);
        log.info("发布商品成功 itemId={} sellerId={} status={}", item.getId(), uid, item.getStatus());
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ItemSaveRequest req) {
        Long uid = UserContext.getUserId();
        Item item = itemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.ITEM_NOT_FOUND);
        }
        if (!uid.equals(item.getSellerId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        int status = item.getStatus() == null ? 0 : item.getStatus();
        if (status != ItemStatusEnum.ON_SALE.getCode() && status != ItemStatusEnum.REJECTED.getCode()) {
            throw new BizException(ErrorCode.ITEM_OFF_SHELF, "该状态下不可编辑");
        }
        if (itemMapper.countActiveOrders(id) > 0) {
            throw new BizException(ErrorCode.ITEM_LOCKED, "有进行中订单，暂不可编辑");
        }

        String title = req.title().trim();
        String description = req.description() == null ? "" : req.description().trim();
        checkSensitive(title + "\n" + description);
        List<String> images = normalizeImages(req.images());
        validateCategory(req.categoryId());

        boolean resubmit = status == ItemStatusEnum.REJECTED.getCode();
        int newStatus = resubmit ? (auditEnabled ? ItemStatusEnum.PENDING_AUDIT.getCode() : ItemStatusEnum.ON_SALE.getCode()) : status;
        String auditRemark = resubmit ? null : item.getAuditRemark();

        LambdaUpdateWrapper<Item> update = new LambdaUpdateWrapper<Item>()
                .eq(Item::getId, id)
                .eq(Item::getStatus, status)
                .set(Item::getCategoryId, req.categoryId())
                .set(Item::getTitle, title)
                .set(Item::getDescription, description)
                .set(Item::getPrice, req.price().setScale(2, RoundingMode.HALF_UP))
                .set(Item::getOriginalPrice, req.originalPrice() == null ? null : req.originalPrice().setScale(2, RoundingMode.HALF_UP))
                .set(Item::getItemCondition, req.itemCondition())
                .set(Item::getCoverUrl, images.isEmpty() ? null : images.get(0))
                .set(Item::getStatus, newStatus)
                .set(Item::getAuditRemark, auditRemark)
                .set(Item::getVersion, (item.getVersion() == null ? 0 : item.getVersion()) + 1);
        int affected = itemMapper.update(null, update);
        if (affected == 0) {
            throw new BizException(ErrorCode.ITEM_OFF_SHELF, "商品状态已变更，请刷新后重试");
        }
        itemImageMapper.delete(new LambdaQueryWrapper<ItemImage>().eq(ItemImage::getItemId, id));
        saveImages(id, images);
        detailCacheService.evict(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offShelf(Long id) {
        Long uid = UserContext.getUserId();
        requireOwnedItem(id, uid);
        int affected = itemMapper.offShelfBySeller(id, uid);
        if (affected == 0) {
            throw new BizException(ErrorCode.ITEM_OFF_SHELF, "仅在售商品可下架");
        }
        detailCacheService.evict(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void relist(Long id) {
        Long uid = UserContext.getUserId();
        requireOwnedItem(id, uid);
        int affected = itemMapper.relist(id, uid);
        if (affected == 0) {
            throw new BizException(ErrorCode.ITEM_CANNOT_RELIST, "该状态下不可上架（仅卖家下架或交付后退款的商品可重新上架）");
        }
        detailCacheService.evict(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Long uid = UserContext.getUserId();
        requireOwnedItem(id, uid);
        if (itemMapper.countActiveOrders(id) > 0) {
            throw new BizException(ErrorCode.ITEM_LOCKED, "有进行中订单，暂不可删除");
        }
        int affected = itemMapper.logicDelete(id, uid);
        if (affected == 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "当前状态不可删除");
        }
        detailCacheService.evict(id);
    }

    @Override
    public PageResult<MyItemVO> myItems(Long sellerId, Integer status, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<Item> wrapper = new LambdaQueryWrapper<Item>().eq(Item::getSellerId, sellerId);
        if (status == null) {
            wrapper.ne(Item::getStatus, ItemStatusEnum.DELETED.getCode());
        } else {
            wrapper.eq(Item::getStatus, status);
        }
        wrapper.orderByDesc(Item::getUpdatedAt).orderByDesc(Item::getId);
        Page<Item> result = itemMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<MyItemVO> list = result.getRecords().stream().map(ItemConverter::toMyItemVO).toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    // ===================== 管理后台 =====================

    @Override
    public PageResult<AdminItemVO> adminPage(Integer status, String keyword, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<Item> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Item::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Item::getTitle, keyword.trim());
        }
        wrapper.orderByDesc(Item::getCreatedAt).orderByDesc(Item::getId);
        Page<Item> result = itemMapper.selectPage(new Page<>(safePage, safeSize), wrapper);

        Set<Long> sellerIds = result.getRecords().stream().map(Item::getSellerId).collect(Collectors.toSet());
        Map<Long, String> nicknames = new HashMap<>();
        if (!sellerIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(sellerIds)) {
                nicknames.put(u.getId(), u.getNickname());
            }
        }
        List<AdminItemVO> list = result.getRecords().stream()
                .map(it -> ItemConverter.toAdminItemVO(it, nicknames.get(it.getSellerId())))
                .toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, boolean approved, String remark) {
        Item item = itemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.ITEM_NOT_FOUND);
        }
        if (item.getStatus() == null || item.getStatus() != ItemStatusEnum.PENDING_AUDIT.getCode()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "仅待审核商品可审核");
        }
        if (!approved && (remark == null || remark.isBlank())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "驳回必须填写审核意见");
        }
        int newStatus = approved ? ItemStatusEnum.ON_SALE.getCode() : ItemStatusEnum.REJECTED.getCode();
        int affected = itemMapper.audit(id, newStatus, remark == null ? null : remark.trim());
        if (affected == 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "商品状态已变更，请刷新后重试");
        }
        detailCacheService.evict(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminOffShelf(Long id, String remark) {
        Item item = itemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.ITEM_NOT_FOUND);
        }
        int affected = itemMapper.adminOffShelf(id, remark == null ? null : remark.trim());
        if (affected == 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "当前状态不可强制下架");
        }
        detailCacheService.evict(id);
    }

    // ===================== 私有辅助 =====================

    private Item requireOwnedItem(Long id, Long uid) {
        Item item = itemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.ITEM_NOT_FOUND);
        }
        if (!uid.equals(item.getSellerId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return item;
    }

    private void checkSensitive(String text) {
        Set<String> hits = sensitiveWordService.findAll(text);
        if (!hits.isEmpty()) {
            throw new BizException(ErrorCode.SENSITIVE_WORD, "内容包含敏感词：" + String.join("、", hits));
        }
    }

    private List<String> normalizeImages(List<String> images) {
        if (images == null) {
            return List.of();
        }
        if (images.size() > MAX_IMAGES) {
            throw new BizException(ErrorCode.IMAGE_LIMIT_EXCEEDED);
        }
        List<String> result = new ArrayList<>();
        for (String raw : images) {
            String url = raw == null ? "" : raw.trim();
            if (url.isEmpty() || url.length() > 255 || !url.startsWith("/files/")) {
                throw new BizException(ErrorCode.PARAM_INVALID, "图片地址不合法");
            }
            result.add(url);
        }
        return result;
    }

    private void validateCategory(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null || category.getStatus() == null || category.getStatus() != 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "分类不存在或已停用");
        }
    }

    private void saveImages(Long itemId, List<String> images) {
        for (int i = 0; i < images.size(); i++) {
            ItemImage image = new ItemImage();
            image.setItemId(itemId);
            image.setUrl(images.get(i));
            image.setSort(i);
            itemImageMapper.insert(image);
        }
    }

    private Set<Long> favoritedItemIds(List<Long> itemIds) {
        LoginUser current = UserContext.get();
        if (current == null || itemIds.isEmpty()) {
            return Set.of();
        }
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, current.getUserId())
                .in(Favorite::getItemId, itemIds));
        return favorites.stream().map(Favorite::getItemId).collect(Collectors.toCollection(HashSet::new));
    }

    private boolean favoriteExists(Long userId, Long itemId) {
        Long count = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getItemId, itemId));
        return count != null && count > 0;
    }
}
