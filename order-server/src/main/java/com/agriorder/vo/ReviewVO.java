package com.agriorder.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewVO {

    private Long id;
    private Long orderId;
    private String orderNo;
    private Long productId;
    private String productName;
    private Long studentId;
    private String studentName;
    /** 1=匿名评价 */
    private Integer anonymous;
    private Integer score;
    private String content;
    private String imageUrls;
    private LocalDateTime createdAt;
}
