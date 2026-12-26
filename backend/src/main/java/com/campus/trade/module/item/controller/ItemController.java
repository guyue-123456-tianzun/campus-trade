package com.campus.trade.module.item.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.item.dto.ItemDetailVO;
import com.campus.trade.module.item.dto.ItemListVO;
import com.campus.trade.module.item.dto.ItemSaveRequest;
import com.campus.trade.module.item.service.ItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

@Tag(name = "商品")
@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    @Operation(summary = "列表 / 搜索（公开；白名单可选鉴权，登录则返回 favorited）")
    @GetMapping
    public Result<PageResult<ItemListVO>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.ok(itemService.page(keyword, categoryId, minPrice, maxPrice, sort, page, size));
    }

    @Operation(summary = "商品详情（公开；异步 +1 浏览量；卖家可查看自己的待审核/下架/驳回商品）")
    @GetMapping("/{id}")
    public Result<ItemDetailVO> detail(@PathVariable Long id, HttpServletRequest request) {
        return Result.ok(itemService.detail(id, resolveClientIp(request)));
    }

    @Operation(summary = "发布商品（登录 + 已认证）")
    @PostMapping
    public Result<Map<String, Object>> publish(@RequestBody @Valid ItemSaveRequest request) {
        Long id = itemService.publish(request);
        return Result.ok(Map.of("id", id));
    }

    @Operation(summary = "编辑商品（仅本人在售/驳回状态；有进行中订单时禁止）")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid ItemSaveRequest request) {
        itemService.update(id, request);
        return Result.ok();
    }

    @Operation(summary = "卖家下架（在售 → 已下架 source=1）")
    @PutMapping("/{id}/off-shelf")
    public Result<Void> offShelf(@PathVariable Long id) {
        itemService.offShelf(id);
        return Result.ok();
    }

    @Operation(summary = "重新上架（仅 source 1/3 且已下架 → 在售）")
    @PutMapping("/{id}/relist")
    public Result<Void> relist(@PathVariable Long id) {
        itemService.relist(id);
        return Result.ok();
    }

    @Operation(summary = "逻辑删除（status=6；有进行中订单时禁止）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        itemService.delete(id);
        return Result.ok();
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
