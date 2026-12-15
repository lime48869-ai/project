package com.agriorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 溯源平台调用留痕
 */
@Data
@TableName("trace_query_log")
public class TraceQueryLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String traceCode;
    private Integer success;
    private Integer costMs;
    private String errorMessage;
    private LocalDateTime createdAt;
}
