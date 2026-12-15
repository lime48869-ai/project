package com.agriorder.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 下单：默认结算购物车中已勾选商品；也可指定商品直接购买
 */
@Data
public class OrderCreateDTO {

    /** 单次下单最多商品行数，防止构造超长清单占用内存与数据库连接 */
    public static final int MAX_ITEM_LINES = 50;
    /** 单个商品累计购买数量上限（与前端步进器、数据库约束保持一致） */
    public static final int MAX_ITEM_QUANTITY = 999;

    @NotNull(message = "请选择收货地址")
    private Long addressId;

    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;

    /** 直接购买时传；为空则取购物车已勾选项 */
    @Valid
    @Size(max = MAX_ITEM_LINES, message = "单次下单商品种类不能超过 " + MAX_ITEM_LINES + " 种")
    private List<BuyItem> items;

    @Data
    public static class BuyItem {

        @NotNull(message = "商品不能为空")
        private Long productId;

        /*
         * 只校验单行还不够：同一商品可能出现多行，合并后仍要再校验一次。
         * 上限同时避免两个接近 Integer.MAX_VALUE 的数量相加后溢出为负数，
         * 负数一旦进入扣减 SQL 就会反向增加库存。
         */
        @NotNull(message = "购买数量不能为空")
        @Min(value = 1, message = "购买数量必须大于 0")
        @Max(value = MAX_ITEM_QUANTITY, message = "单个商品购买数量不能超过 " + MAX_ITEM_QUANTITY)
        private Integer quantity;
    }
}
