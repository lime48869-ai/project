package com.agriorder.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatItemVO {

    /** 状态编码 / 商品 id / 日期 */
    private String code;
    private String name;
    private long count;
    private java.math.BigDecimal amount;
}
