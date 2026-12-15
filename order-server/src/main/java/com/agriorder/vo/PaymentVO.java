package com.agriorder.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentVO {

    private Long id;
    private String payNo;
    private Long orderId;
    private String type;
    private String typeName;
    private String payMethod;
    private BigDecimal amount;
    private String status;
    private LocalDateTime paidTime;
    private String remark;
}
