package com.agriorder.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 统计看板：完成率、缺货次数、状态分布、销量、履约时长
 */
@Data
public class StatsOverviewVO {

    private long totalOrders;
    private long todayOrders;
    private long signedOrders;
    private long cancelledOrders;
    private long outOfStockCount;
    private long deliveringOrders;
    private long pendingStockOrders;
    private BigDecimal totalSales;
    private BigDecimal todaySales;
    /** 完成率 = SIGNED / 全部订单 */
    private BigDecimal completionRate;
    /** 平均履约时长（分钟）= 签收时间 - 下单时间 */
    private long avgFulfillMinutes;

    private List<StatItemVO> statusStats = new ArrayList<>();
    private List<StatItemVO> salesTop = new ArrayList<>();
    private List<StatItemVO> trend = new ArrayList<>();
}
