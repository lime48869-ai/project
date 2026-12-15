package com.agriorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("payment_record")
public class PaymentRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String payNo;
    private Long orderId;
    /** PAY / REFUND */
    private String type;
    private String payMethod;
    private BigDecimal amount;
    /** SUCCESS / FAILED / PROCESSING */
    private String status;
    private LocalDateTime paidTime;
    private String remark;
}
