package com.agriorder.mapper;

import com.agriorder.entity.PaymentRecord;
import com.agriorder.vo.PaymentVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface PaymentRecordMapper extends BaseMapper<PaymentRecord> {

    @Select("""
            <script>
            SELECT pr.id, pr.pay_no, pr.order_id, pr.type, pr.pay_method, pr.amount,
                   pr.status, pr.paid_time, pr.remark
            FROM payment_record pr
            JOIN sale_order o ON o.id = pr.order_id
            <where>
                <if test="studentId != null">AND o.student_id = #{studentId}</if>
                <if test="merchantId != null">AND o.merchant_id = #{merchantId}</if>
                <if test="orderId != null">AND pr.order_id = #{orderId}</if>
                <if test="type != null and type != ''">AND pr.type = #{type}</if>
            </where>
            ORDER BY pr.paid_time DESC, pr.id DESC
            </script>
            """)
    IPage<PaymentVO> selectVoPage(IPage<PaymentVO> page,
                                  @Param("studentId") Long studentId,
                                  @Param("merchantId") Long merchantId,
                                  @Param("orderId") Long orderId,
                                  @Param("type") String type);

    @Select("""
            SELECT id, pay_no, order_id, type, pay_method, amount, status, paid_time, remark
            FROM payment_record WHERE order_id = #{orderId} ORDER BY id ASC
            """)
    List<PaymentVO> selectVoByOrderId(@Param("orderId") Long orderId);
}
