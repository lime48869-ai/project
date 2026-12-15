package com.agriorder.service.impl;

import com.agriorder.common.OrderStatus;
import com.agriorder.common.UserContext;
import com.agriorder.entity.SaleOrder;
import com.agriorder.mapper.SaleOrderMapper;
import com.agriorder.mapper.StatsMapper;
import com.agriorder.service.StatsService;
import com.agriorder.vo.StatItemVO;
import com.agriorder.vo.StatsOverviewVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("MM-dd");

    private final SaleOrderMapper orderMapper;
    private final StatsMapper statsMapper;

    @Override
    public StatsOverviewVO overview() {
        Long merchantId = "MERCHANT".equals(UserContext.getRole()) ? UserContext.getUserId() : null;
        StatsOverviewVO vo = new StatsOverviewVO();

        long total = orderMapper.selectCount(baseQuery(merchantId));
        vo.setTotalOrders(total);
        vo.setTodayOrders(orderMapper.selectCount(baseQuery(merchantId)
                .ge(SaleOrder::getCreatedAt, LocalDate.now().atStartOfDay())));
        vo.setSignedOrders(countByStatus(merchantId, OrderStatus.SIGNED));
        vo.setCancelledOrders(countByStatus(merchantId, OrderStatus.CANCELLED));
        vo.setDeliveringOrders(countByStatus(merchantId, OrderStatus.DELIVERING));
        vo.setPendingStockOrders(countByStatus(merchantId, OrderStatus.PAID));

        // 缺货取消：PAID → CANCELLED，用状态日志动作区分
        vo.setOutOfStockCount(orderMapper.selectCount(baseQuery(merchantId)
                .eq(SaleOrder::getStatus, OrderStatus.CANCELLED.getCode())
                .apply("EXISTS (SELECT 1 FROM order_status_log l WHERE l.order_id = sale_order.id "
                        + "AND l.action = 'CANCEL' AND l.remark LIKE '%缺货%')")));

        BigDecimal sales = statsMapper.totalSales(merchantId);
        vo.setTotalSales(sales == null ? BigDecimal.ZERO : sales);
        BigDecimal todaySales = orderMapper.selectList(baseQuery(merchantId)
                        .ge(SaleOrder::getCreatedAt, LocalDate.now().atStartOfDay())
                        .in(SaleOrder::getStatus, "PAID", "STOCKED", "DELIVERING", "SIGNED"))
                .stream().map(SaleOrder::getTotalAmount)
                .filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        vo.setTodaySales(todaySales);

        if (total > 0) {
            vo.setCompletionRate(BigDecimal.valueOf(vo.getSignedOrders() * 100.0 / total)
                    .setScale(1, RoundingMode.HALF_UP));
        } else {
            vo.setCompletionRate(BigDecimal.ZERO);
        }
        BigDecimal avg = statsMapper.avgFulfillMinutes(merchantId);
        vo.setAvgFulfillMinutes(avg == null ? 0 : avg.longValue());

        // 状态分布补齐 8 种状态
        Map<String, StatItemVO> counted = statsMapper.countByStatus(merchantId).stream()
                .collect(Collectors.toMap(StatItemVO::getCode, s -> s, (a, b) -> a));
        List<StatItemVO> statusStats = new ArrayList<>();
        for (OrderStatus s : OrderStatus.values()) {
            StatItemVO item = counted.getOrDefault(s.getCode(),
                    new StatItemVO(s.getCode(), s.getLabel(), 0, BigDecimal.ZERO));
            item.setName(s.getLabel());
            statusStats.add(item);
        }
        vo.setStatusStats(statusStats);
        vo.setSalesTop(statsMapper.salesTop(merchantId));

        // 近 7 日趋势补齐连续 7 个自然日（无单日期补 0）
        Map<String, StatItemVO> rawTrend = statsMapper.trend7d(merchantId).stream()
                .collect(Collectors.toMap(StatItemVO::getCode, t -> t, (a, b) -> a));
        List<StatItemVO> trend = new ArrayList<>(7);
        for (int i = 6; i >= 0; i--) {
            String day = LocalDate.now().minusDays(i).format(DAY_FMT);
            trend.add(rawTrend.getOrDefault(day, new StatItemVO(day, day, 0, BigDecimal.ZERO)));
        }
        vo.setTrend(trend);
        return vo;
    }

    private LambdaQueryWrapper<SaleOrder> baseQuery(Long merchantId) {
        LambdaQueryWrapper<SaleOrder> qw = Wrappers.lambdaQuery();
        if (merchantId != null) {
            qw.eq(SaleOrder::getMerchantId, merchantId);
        }
        return qw;
    }

    private long countByStatus(Long merchantId, OrderStatus status) {
        return orderMapper.selectCount(baseQuery(merchantId)
                .eq(SaleOrder::getStatus, status.getCode()));
    }
}
