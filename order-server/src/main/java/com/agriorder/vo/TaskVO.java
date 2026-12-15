package com.agriorder.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TaskVO {

    private Long id;
    private Long orderId;
    private String orderNo;
    private Long riderId;
    private String riderName;
    private String status;
    private String statusName;
    /** PLATFORM 平台配送 / MERCHANT 商家自配送 */
    private String deliveryMode;
    private String deliveryModeName;
    private LocalDateTime claimTime;
    private LocalDateTime deliverTime;
    private String remark;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private String merchantName;
    private BigDecimal totalAmount;
    private Integer itemCount;
    private LocalDateTime createdAt;
}
