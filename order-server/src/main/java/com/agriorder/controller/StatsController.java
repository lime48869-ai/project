package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.Result;
import com.agriorder.service.StatsService;
import com.agriorder.vo.StatsOverviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "14-统计看板", description = "完成率、状态分布、销量、履约时长")
@RestController
@RequestMapping("/api/stats")
@RequireRole({"ADMIN", "MERCHANT"})
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @Operation(summary = "看板概览")
    @GetMapping("/overview")
    public Result<StatsOverviewVO> overview() {
        return Result.ok(statsService.overview());
    }
}
