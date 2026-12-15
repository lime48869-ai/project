package com.agriorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("delivery_task")
public class DeliveryTask {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long riderId;
    /** PENDING / CLAIMED / DELIVERED / REJECTED */
    private String status;
    private LocalDateTime claimTime;
    private LocalDateTime deliverTime;
    private String remark;
}
