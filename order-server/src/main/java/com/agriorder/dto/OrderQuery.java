package com.agriorder.dto;

import com.agriorder.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class OrderQuery extends PageQuery {

    private String keyword;
    private String status;
    /** 管理员/商户可按学生、商户过滤 */
    private Long studentId;
    private Long merchantId;
    /** 骑手视角：只返回自己已接单的订单 */
    private Long riderId;
    /**
     * 内部标志：当前视角不允许看到收货人信息时置 true，
     * 关键字只匹配订单号，避免通过姓名搜索反推身份。
     */
    private Boolean hideReceiver;
}
