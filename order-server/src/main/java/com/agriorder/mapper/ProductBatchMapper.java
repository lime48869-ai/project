package com.agriorder.mapper;

import com.agriorder.entity.ProductBatch;
import com.agriorder.vo.BatchVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ProductBatchMapper extends BaseMapper<ProductBatch> {

    @Select("""
            <script>
            SELECT pb.id, pb.product_id, p.product_name, pb.trace_code, pb.source_batch_no,
                   pb.inbound_quantity, pb.remain_quantity, pb.produce_date, pb.expire_date,
                   pb.inbound_time, pb.status
            FROM product_batch pb
            JOIN product p ON p.id = pb.product_id
            <where>
                <if test="keyword != null and keyword != ''">
                    AND (pb.trace_code LIKE CONCAT('%', #{keyword}, '%')
                         OR p.product_name LIKE CONCAT('%', #{keyword}, '%'))
                </if>
                <if test="productId != null">AND pb.product_id = #{productId}</if>
                <if test="merchantId != null">AND p.producer_id = #{merchantId}</if>
                <if test="status != null and status != ''">AND pb.status = #{status}</if>
            </where>
            ORDER BY pb.inbound_time DESC, pb.id DESC
            </script>
            """)
    IPage<BatchVO> selectVoPage(IPage<BatchVO> page,
                                @Param("keyword") String keyword,
                                @Param("productId") Long productId,
                                @Param("merchantId") Long merchantId,
                                @Param("status") String status);

    /**
     * 可售批次：正常状态 + 有余量 + 未过期。
     * 原先只判断 remain_quantity > 0 和 status = NORMAL，过期批次仍会进入购物车与下单流程；
     * 排序改为先到期先出（FEFO），同到期日再按入库时间先进先出。
     */
    @Select("""
            SELECT pb.id, pb.product_id, p.product_name, pb.trace_code, pb.source_batch_no,
                   pb.inbound_quantity, pb.remain_quantity, pb.produce_date, pb.expire_date,
                   pb.inbound_time, pb.status
            FROM product_batch pb
            JOIN product p ON p.id = pb.product_id
            WHERE pb.product_id = #{productId}
              AND pb.remain_quantity > 0
              AND pb.status = 'NORMAL'
              AND (pb.expire_date IS NULL OR pb.expire_date >= CURDATE())
            ORDER BY pb.expire_date IS NULL, pb.expire_date ASC, pb.inbound_time ASC, pb.id ASC
            """)
    List<BatchVO> selectAvailableByProduct(@Param("productId") Long productId);

    /**
     * 条件扣减批次余量，余量为 0 时置为售罄。
     * 扣减时再次核对状态与有效期——批次可能在用户浏览期间被召回或过期，
     * 只在查询时过滤不足以保证出库时仍然可售。
     * <p>
     * 注意 {@code status = IF(remain_quantity <= 0 ...)} 里的列名不要再减一次 qty：
     * MySQL 单表 UPDATE 的 SET 子句从左到右求值，第二个赋值读到的
     * remain_quantity 已经是扣减后的新值。
     */
    @org.apache.ibatis.annotations.Update("""
            UPDATE product_batch
            SET remain_quantity = remain_quantity - #{qty},
                status = IF(remain_quantity <= 0, 'SOLD_OUT', status)
            WHERE id = #{id}
              AND remain_quantity >= #{qty}
              AND #{qty} > 0
              AND status = 'NORMAL'
              AND (expire_date IS NULL OR expire_date >= CURDATE())
            """)
    int deductRemain(@Param("id") Long id, @Param("qty") int qty);

    /**
     * 取消/拒收回补批次余量。
     * 1. 只把「售罄」改回正常，已下架/待核验的批次不会被回补逻辑重新上架；
     * 2. 已过期批次保持售罄，不再可售；
     * 3. {@code remain_quantity + qty <= inbound_quantity} 是账本守恒约束，
     *    重复回补会被拒绝，避免同一订单取消两次把余量刷到超过入库量。
     */
    @org.apache.ibatis.annotations.Update("""
            UPDATE product_batch
            SET remain_quantity = remain_quantity + #{qty},
                status = IF(status = 'SOLD_OUT'
                            AND (expire_date IS NULL OR expire_date >= CURDATE()),
                            'NORMAL', status)
            WHERE id = #{id}
              AND #{qty} > 0
              AND remain_quantity + #{qty} <= inbound_quantity
            """)
    int restoreRemain(@Param("id") Long id, @Param("qty") int qty);

    @Select("""
            SELECT COUNT(*)
            FROM product_batch
            WHERE trace_code = #{code}
              AND status = 'NORMAL'
              AND remain_quantity > 0
              AND (expire_date IS NULL OR expire_date >= CURDATE())
            """)
    long countActiveByTraceCode(@Param("code") String code);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM product_batch pb
            JOIN product p ON p.id = pb.product_id
            WHERE pb.trace_code = #{code}
            <if test="merchantId != null">AND p.producer_id = #{merchantId}</if>
            </script>
            """)
    long countByTraceCodeAndMerchant(@Param("code") String code, @Param("merchantId") Long merchantId);
}
