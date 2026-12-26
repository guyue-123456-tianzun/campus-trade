package com.campus.trade.module.item.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.item.dto.MyItemVO;
import com.campus.trade.module.item.service.ItemService;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "商品")
@RestController
@RequestMapping("/api/users/me/items")
@RequiredArgsConstructor
public class MyItemController {

    private final ItemService itemService;

    @Operation(summary = "我的商品（按状态筛选；默认不含已删除）")
    @GetMapping
    public Result<PageResult<MyItemVO>> myItems(@RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return Result.ok(itemService.myItems(UserContext.getUserId(), status, page, size));
    }
}
