package com.agriorder.mapper;

import com.agriorder.entity.SaleOrderItem;
import com.agriorder.vo.OrderItemVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SaleOrderItemMapper extends BaseMapper<SaleOrderItem> {

    @Select("""
            SELECT i.id, i.product_id, i.product_name, i.price, i.quantity, i.subtotal,
                   i.product_batch_id, i.trace_code, p.cover_url
            FROM sale_order_item i
            LEFT JOIN product p ON p.id = i.product_id
            WHERE i.order_id = #{orderId}
            ORDER BY i.id ASC
            """)
    List<OrderItemVO> selectVoByOrderId(@Param("orderId") Long orderId);

    /**
     * 统计该溯源码在「当前视角可见的订单」中出现的次数。
     * 三个条件都为空时表示管理员视角，任意订单命中即可。
     * 仅统计已支付及之后的有效订单：未支付、已取消、已退款、已拒收的订单
     * 不再授予履历查看资格，避免「下单即解锁、取消仍可查」。
     */
    @Select("""
            <script>
            SELECT COUNT(*)
            FROM sale_order_item i
            JOIN sale_order o ON o.id = i.order_id
            WHERE i.trace_code = #{code}
            AND o.status IN ('PAID', 'STOCKED', 'DELIVERING', 'SIGNED')
            <if test="studentId != null">AND o.student_id = #{studentId}</if>
            <if test="merchantId != null">AND o.merchant_id = #{merchantId}</if>
            <if test="riderId != null">
                AND EXISTS (SELECT 1 FROM delivery_task t
                            WHERE t.order_id = o.id AND t.rider_id = #{riderId})
            </if>
            </script>
            """)
    long countByTraceCode(@Param("code") String code,
                          @Param("studentId") Long studentId,
                          @Param("merchantId") Long merchantId,
                          @Param("riderId") Long riderId);
}
