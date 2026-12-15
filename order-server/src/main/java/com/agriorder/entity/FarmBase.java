package com.agriorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("farm_base")
public class FarmBase {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String baseName;
    private String location;
    private BigDecimal area;
    private Long managerId;
    private String description;
    private LocalDateTime createdAt;
}
