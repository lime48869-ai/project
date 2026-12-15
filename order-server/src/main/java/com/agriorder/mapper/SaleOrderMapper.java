package com.agriorder.mapper;

import com.agriorder.dto.OrderQuery;
import com.agriorder.entity.SaleOrder;
import com.agriorder.vo.OrderVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface SaleOrderMapper extends BaseMapper<SaleOrder> {

    @Select("""
            <script>
            SELECT o.id, o.order_no, o.student_id, s.real_name AS student_name,
                   o.merchant_id, m.org_name AS merchant_name, o.total_amount, o.status,
                   o.delivery_mode,
                   o.receiver_name, o.receiver_phone, o.receiver_address, o.remark,
                   o.paid_at, o.finished_at, o.created_at,
                   (SELECT COUNT(*) FROM sale_order_item i WHERE i.order_id = o.id) AS item_count
            FROM sale_order o
            LEFT JOIN sys_user s ON s.id = o.student_id
            LEFT JOIN sys_user m ON m.id = o.merchant_id
            <where>
                <if test="q.keyword != null and q.keyword != ''">
                    AND (o.order_no LIKE CONCAT('%', #{q.keyword}, '%')
                    <if test="q.hideReceiver == null or q.hideReceiver == false">
                         OR o.receiver_name LIKE CONCAT('%', #{q.keyword}, '%')
                    </if>
                    )
                </if>
                <if test="q.status != null and q.status != ''">AND o.status = #{q.status}</if>
                <if test="q.studentId != null">AND o.student_id = #{q.studentId}</if>
                <if test="q.merchantId != null">AND o.merchant_id = #{q.merchantId}</if>
                <if test="q.riderId != null">
                    AND EXISTS (SELECT 1 FROM delivery_task t
                                WHERE t.order_id = o.id AND t.rider_id = #{q.riderId})
                </if>
            </where>
            ORDER BY o.created_at DESC, o.id DESC
            </script>
            """)
    IPage<OrderVO> selectVoPage(IPage<OrderVO> page, @Param("q") OrderQuery query);

    @Select("""
            SELECT o.id, o.order_no, o.student_id, s.real_name AS student_name,
                   o.merchant_id, m.org_name AS merchant_name, o.total_amount, o.status,
                   o.delivery_mode,
                   o.receiver_name, o.receiver_phone, o.receiver_address, o.remark,
                   o.paid_at, o.finished_at, o.created_at,
                   (SELECT COUNT(*) FROM sale_order_item i WHERE i.order_id = o.id) AS item_count
            FROM sale_order o
            LEFT JOIN sys_user s ON s.id = o.student_id
            LEFT JOIN sys_user m ON m.id = o.merchant_id
            WHERE o.id = #{id}
            """)
    OrderVO selectVoById(@Param("id") Long id);

    /**
     * 条件状态流转：只有当前状态仍等于 expected 时才更新，返回受影响行数。
     * 返回 0 表示状态已被其他事务改变（并发支付、重复取消、骑手抢单等），
     * 调用方必须放弃本次操作的业务副作用，不能继续回补库存或写流水。
     */
    @Update("""
            UPDATE sale_order
            SET status = #{target}
            WHERE id = #{id} AND status = #{expected}
            """)
    int updateStatusIfMatch(@Param("id") Long id,
                            @Param("expected") String expected,
                            @Param("target") String target);

    @Update("UPDATE sale_order SET paid_at = #{time} WHERE id = #{id}")
    int markPaid(@Param("id") Long id, @Param("time") LocalDateTime time);

    @Update("UPDATE sale_order SET finished_at = #{time} WHERE id = #{id}")
    int markFinished(@Param("id") Long id, @Param("time") LocalDateTime time);
}
