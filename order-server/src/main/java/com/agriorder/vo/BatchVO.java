package com.agriorder.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class BatchVO {

    private Long id;
    private Long productId;
    private String productName;
    private String traceCode;
    private String sourceBatchNo;
    private Integer inboundQuantity;
    private Integer remainQuantity;
    private LocalDate produceDate;
    private LocalDate expireDate;
    private LocalDateTime inboundTime;
    private String status;
    private String statusName;
}
