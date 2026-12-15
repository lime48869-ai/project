package com.agriorder.mapper;

import com.agriorder.entity.DeliveryTask;
import com.agriorder.vo.TaskVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface DeliveryTaskMapper extends BaseMapper<DeliveryTask> {

    /**
     * 条件接单：只有任务仍处于 PENDING 且无人认领时才写入骑手。
     * 返回 0 表示已被其他骑手抢走，调用方必须放弃后续订单状态更新。
     */
    @Update("""
            UPDATE delivery_task
            SET rider_id = #{riderId}, status = 'CLAIMED', claim_time = #{time}
            WHERE id = #{id} AND status = 'PENDING' AND rider_id IS NULL
            """)
    int claimIfPending(@Param("id") Long id,
                       @Param("riderId") Long riderId,
                       @Param("time") LocalDateTime time);

    /** 条件完成：只有已认领任务能置为已送达 */
    @Update("""
            UPDATE delivery_task
            SET status = 'DELIVERED', deliver_time = #{time}
            WHERE id = #{id} AND status = 'CLAIMED'
            """)
    int markDelivered(@Param("id") Long id, @Param("time") LocalDateTime time);

    @Select("""
            <script>
            SELECT t.id, t.order_id, o.order_no, t.rider_id, r.real_name AS rider_name,
                   t.status, t.claim_time, t.deliver_time, t.remark,
                   o.receiver_name, o.receiver_phone, o.receiver_address,
                   m.org_name AS merchant_name, o.total_amount, o.created_at, o.delivery_mode,
                   (SELECT COUNT(*) FROM sale_order_item i WHERE i.order_id = o.id) AS item_count
            FROM delivery_task t
            JOIN sale_order o ON o.id = t.order_id
            LEFT JOIN sys_user r ON r.id = t.rider_id
            LEFT JOIN sys_user m ON m.id = o.merchant_id
            <where>
                <if test="status != null and status != ''">AND t.status = #{status}</if>
                <if test="riderId != null">AND t.rider_id = #{riderId}</if>
                <if test="keyword != null and keyword != ''">
                    AND (o.order_no LIKE CONCAT('%', #{keyword}, '%')
                         OR o.receiver_name LIKE CONCAT('%', #{keyword}, '%'))
                </if>
            </where>
            ORDER BY t.id DESC
            </script>
            """)
    List<TaskVO> selectVoList(@Param("status") String status,
                              @Param("riderId") Long riderId,
                              @Param("keyword") String keyword);

    @Select("""
            SELECT t.id, t.order_id, o.order_no, t.rider_id, r.real_name AS rider_name,
                   t.status, t.claim_time, t.deliver_time, t.remark,
                   o.receiver_name, o.receiver_phone, o.receiver_address,
                   m.org_name AS merchant_name, o.total_amount, o.created_at, o.delivery_mode,
                   (SELECT COUNT(*) FROM sale_order_item i WHERE i.order_id = o.id) AS item_count
            FROM delivery_task t
            JOIN sale_order o ON o.id = t.order_id
            LEFT JOIN sys_user r ON r.id = t.rider_id
            LEFT JOIN sys_user m ON m.id = o.merchant_id
            WHERE t.order_id = #{orderId}
            """)
    TaskVO selectVoByOrderId(@Param("orderId") Long orderId);
}
