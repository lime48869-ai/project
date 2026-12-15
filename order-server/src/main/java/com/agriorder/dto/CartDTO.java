package com.agriorder.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CartDTO {

    @NotNull(message = "请选择商品")
    private Long productId;

    @NotNull(message = "请填写数量")
    @Min(value = 1, message = "数量至少为 1")
    @Max(value = OrderCreateDTO.MAX_ITEM_QUANTITY,
            message = "单个商品数量不能超过 " + OrderCreateDTO.MAX_ITEM_QUANTITY)
    private Integer quantity;
}
