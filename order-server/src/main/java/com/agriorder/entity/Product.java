package com.agriorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long categoryId;
    private String productName;
    private String spec;
    private String unit;
    private BigDecimal price;
    private Integer stock;
    private Integer salesCount;
    private Long producerId;
    private Long baseId;
    private String coverUrl;
    private String description;
    /** 0 上架 1 下架 */
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
