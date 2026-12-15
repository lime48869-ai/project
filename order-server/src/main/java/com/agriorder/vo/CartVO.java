package com.agriorder.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartVO {

    private Long id;
    private Long productId;
    private String productName;
    private String spec;
    private String unit;
    private String coverUrl;
    private BigDecimal price;
    private Integer stock;
    private Integer quantity;
    private BigDecimal subtotal;
    private Integer selected;
    private Long merchantId;
    private String merchantName;
    /** 是否可结算（上架且有库存） */
    private Boolean available;
}
