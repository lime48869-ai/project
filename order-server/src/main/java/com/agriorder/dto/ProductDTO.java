package com.agriorder.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductDTO {

    private Long id;

    @NotNull(message = "请选择品类")
    private Long categoryId;

    @NotBlank(message = "商品名称不能为空")
    private String productName;

    private String spec;
    private String unit;

    @NotNull(message = "请填写价格")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    private BigDecimal price;

    private Long baseId;
    private String coverUrl;
    private String description;
    /** 0 上架 1 下架 */
    private Integer status;
}
