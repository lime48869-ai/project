package com.agriorder.controller;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.Result;
import com.agriorder.dto.ReviewDTO;
import com.agriorder.service.ReviewService;
import com.agriorder.vo.ReviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "11-商品评价", description = "签收后评价与商品评价列表")
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "发表评价（学生）")
    @PostMapping
    @RequireRole("STUDENT")
    public Result<Void> create(@Valid @RequestBody ReviewDTO dto) {
        reviewService.create(dto);
        return Result.ok("评价成功", null);
    }

    @Operation(summary = "商品评价列表")
    @GetMapping("/product/{productId}")
    public Result<List<ReviewVO>> byProduct(@PathVariable Long productId) {
        return Result.ok(reviewService.byProduct(productId));
    }

    @Operation(summary = "我的评价")
    @GetMapping("/my")
    @RequireRole("STUDENT")
    public Result<List<ReviewVO>> my() {
        return Result.ok(reviewService.my());
    }
}
