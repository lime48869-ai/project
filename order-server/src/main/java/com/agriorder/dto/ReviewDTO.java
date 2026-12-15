package com.agriorder.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReviewDTO {

    @NotNull(message = "请选择订单")
    private Long orderId;

    @NotNull(message = "请选择商品")
    private Long productId;

    @NotNull(message = "请评分")
    @Min(value = 1, message = "评分 1-5 星")
    @Max(value = 5, message = "评分 1-5 星")
    private Integer score;

    /** 是否匿名评价：true 时不展示昵称 */
    private Boolean anonymous;

    private String content;
    private String imageUrls;
}
