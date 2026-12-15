package com.agriorder.controller;

import com.agriorder.common.Result;
import com.agriorder.entity.FarmBase;
import com.agriorder.mapper.FarmBaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 产地基地（只读，供商品维护选择产地）
 */
@Tag(name = "17-产地基地", description = "商品产地选择")
@RestController
@RequestMapping("/api/bases")
@RequiredArgsConstructor
public class BaseController {

    private final FarmBaseMapper baseMapper;

    @Operation(summary = "基地列表")
    @GetMapping
    public Result<List<FarmBase>> list() {
        return Result.ok(baseMapper.selectList(
                Wrappers.<FarmBase>lambdaQuery().orderByAsc(FarmBase::getId)));
    }
}
