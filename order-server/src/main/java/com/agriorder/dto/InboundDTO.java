package com.agriorder.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 按溯源码入库
 */
@Data
public class InboundDTO {

    @NotNull(message = "请选择商品")
    private Long productId;

    @NotBlank(message = "请填写溯源码")
    private String traceCode;

    @NotNull(message = "请填写入库数量")
    @Min(value = 1, message = "入库数量必须大于 0")
    private Integer inboundQuantity;

    private LocalDate expireDate;
    private String remark;
}
