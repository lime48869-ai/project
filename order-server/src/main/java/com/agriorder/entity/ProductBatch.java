package com.agriorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 商品溯源批次（与溯源平台以 trace_code 对接）
 */
@Data
@TableName("product_batch")
public class ProductBatch {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private String traceCode;
    private String sourceBatchNo;
    private Integer inboundQuantity;
    private Integer remainQuantity;
    private LocalDate produceDate;
    private LocalDate expireDate;
    private LocalDateTime inboundTime;
    /** NORMAL / SOLD_OUT / OFF */
    private String status;
}
