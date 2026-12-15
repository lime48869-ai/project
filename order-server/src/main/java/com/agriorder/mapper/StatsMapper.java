package com.agriorder.mapper;

import com.agriorder.vo.StatItemVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

/**
 * 统计查询（只读聚合；merchantId 非空时按商户维度隔离统计）
 */
public interface StatsMapper {

    @Select("""
            <script>
            SELECT status AS code, COUNT(*) AS count, IFNULL(SUM(total_amount), 0) AS amount
            FROM sale_order
            <where>
                <if test="merchantId != null">AND merchant_id = #{merchantId}</if>
            </where>
            GROUP BY status
            </script>
            """)
    List<StatItemVO> countByStatus(@Param("merchantId") Long merchantId);

    @Select("""
            <script>
            SELECT p.id AS code, p.product_name AS name, SUM(i.quantity) AS count, SUM(i.subtotal) AS amount
            FROM sale_order_item i
            JOIN sale_order o ON o.id = i.order_id
            JOIN product p ON p.id = i.product_id
            WHERE o.status IN ('PAID', 'STOCKED', 'DELIVERING', 'SIGNED')
            <if test="merchantId != null">AND o.merchant_id = #{merchantId}</if>
            GROUP BY p.id, p.product_name
            ORDER BY count DESC
            LIMIT 5
            </script>
            """)
    List<StatItemVO> salesTop(@Param("merchantId") Long merchantId);

    @Select("""
            <script>
            SELECT DATE_FORMAT(created_at, '%m-%d') AS code, DATE_FORMAT(created_at, '%m-%d') AS name,
                   COUNT(*) AS count, IFNULL(SUM(total_amount), 0) AS amount
            FROM sale_order
            WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)
            <if test="merchantId != null">AND merchant_id = #{merchantId}</if>
            GROUP BY DATE_FORMAT(created_at, '%m-%d')
            ORDER BY code ASC
            </script>
            """)
    List<StatItemVO> trend7d(@Param("merchantId") Long merchantId);

    @Select("""
            <script>
            SELECT IFNULL(AVG(TIMESTAMPDIFF(MINUTE, created_at, finished_at)), 0)
            FROM sale_order
            WHERE status = 'SIGNED' AND finished_at IS NOT NULL
            <if test="merchantId != null">AND merchant_id = #{merchantId}</if>
            </script>
            """)
    BigDecimal avgFulfillMinutes(@Param("merchantId") Long merchantId);

    @Select("""
            <script>
            SELECT IFNULL(SUM(total_amount), 0) FROM sale_order
            WHERE status IN ('PAID', 'STOCKED', 'DELIVERING', 'SIGNED')
            <if test="merchantId != null">AND merchant_id = #{merchantId}</if>
            </script>
            """)
    BigDecimal totalSales(@Param("merchantId") Long merchantId);
}
