package com.campus.trade.module.item.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.item.dto.ItemListVO;
import com.campus.trade.module.item.service.FavoriteService;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "收藏")
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @Operation(summary = "收藏商品（幂等；fav_count +1；记录行为权重 3）")
    @PostMapping("/{itemId}")
    public Result<Void> add(@PathVariable Long itemId) {
        favoriteService.add(UserContext.getUserId(), itemId);
        return Result.ok();
    }

    @Operation(summary = "取消收藏（幂等）")
    @DeleteMapping("/{itemId}")
    public Result<Void> remove(@PathVariable Long itemId) {
        favoriteService.remove(UserContext.getUserId(), itemId);
        return Result.ok();
    }

    @Operation(summary = "我的收藏（分页）")
    @GetMapping
    public Result<PageResult<ItemListVO>> page(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size) {
        return Result.ok(favoriteService.page(UserContext.getUserId(), page, size));
    }
}
