package com.agriorder.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductVO {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String productName;
    private String spec;
    private String unit;
    private BigDecimal price;
    private Integer stock;
    private Integer salesCount;
    private Long producerId;
    private String merchantName;
    private String merchantOrg;
    private Long baseId;
    private String baseName;
    private String coverUrl;
    private String description;
    private Integer status;
    /** 可售溯源批次数 */
    private Integer batchCount;
    private LocalDateTime createdAt;
}
