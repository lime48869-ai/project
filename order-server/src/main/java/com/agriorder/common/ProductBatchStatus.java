package com.agriorder.common;

/**
 * 商品批次状态。
 * 引入 PENDING 的目的：溯源服务不可用时不能再把批次直接当作正常可售库存，
 * 否则「查不到来源」会被当作「来源没问题」。待核验批次不进入可售查询，
 * 必须由管理员确认来源后手工放行。
 */
public final class ProductBatchStatus {

    /** 待核验：来源未确认（溯源服务不可用等），不可售 */
    public static final String PENDING = "PENDING";
    /** 正常可售 */
    public static final String NORMAL = "NORMAL";
    /** 已售罄 */
    public static final String SOLD_OUT = "SOLD_OUT";
    /** 已下架 / 已冻结 */
    public static final String OFF = "OFF";

    private ProductBatchStatus() {
    }

    public static String labelOf(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case PENDING -> "待核验";
            case NORMAL -> "正常";
            case SOLD_OUT -> "已售罄";
            case OFF -> "已下架";
            default -> status;
        };
    }
}
