package com.agriorder.dto;

import com.agriorder.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ProductQuery extends PageQuery {

    private String keyword;
    private Long categoryId;
    private Integer status;
    /** 商户端只看自己的商品 */
    private Boolean onlyMine;
    /** 销量 / 价格 / 最新 */
    private String sortBy;
}
