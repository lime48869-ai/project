package com.agriorder.service;

import com.agriorder.common.PageResult;
import com.agriorder.dto.OrderCreateDTO;
import com.agriorder.dto.OrderQuery;
import com.agriorder.vo.OrderDetailVO;
import com.agriorder.vo.OrderVO;

import java.util.List;

public interface OrderService {

    /** 下单：按商户拆单，条件扣减库存与批次余量 */
    List<OrderVO> create(OrderCreateDTO dto);

    PageResult<OrderVO> page(OrderQuery query);

    /** 当前用户是否买过该溯源码（用于限制溯源查询） */
    boolean ownsTraceCode(String traceCode);

    OrderDetailVO detail(Long id);

    /** 模拟支付 */
    void pay(Long id);

    /** 取消：CREATED 学生取消 / PAID 商户缺货取消（回补库存 + 退款） */
    void cancel(Long id, String reason);

    /**
     * 商户备货。
     *
     * @param deliveryMode PLATFORM 平台配送（默认，生成骑手任务）/ MERCHANT 商家自配送（不推送骑手）
     */
    void stock(Long id, String deliveryMode);

    /** 商家自配送发车：STOCKED → DELIVERING，不经过骑手 */
    void deliver(Long id);

    /** 签收（学生确认或骑手送达） */
    void sign(Long id);

    /** 拒收：回补库存 + 自动退款 */
    void reject(Long id, String reason);
}
