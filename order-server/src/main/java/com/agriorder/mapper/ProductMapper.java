package com.agriorder.mapper;

import com.agriorder.dto.ProductQuery;
import com.agriorder.entity.Product;
import com.agriorder.vo.ProductVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 商品：CRUD 走 BaseMapper，列表与详情用联表查询直接返回 VO（避免 N+1）
 */
public interface ProductMapper extends BaseMapper<Product> {

    @Select("""
            <script>
            SELECT p.id, p.category_id, c.name AS category_name, p.product_name, p.spec, p.unit,
                   p.price, p.stock, p.sales_count, p.producer_id,
                   u.real_name AS merchant_name, u.org_name AS merchant_org,
                   p.base_id, b.base_name, p.cover_url, p.description, p.status, p.created_at,
                   (SELECT COUNT(*) FROM product_batch pb
                    WHERE pb.product_id = p.id
                      AND pb.status = 'NORMAL'
                      AND pb.remain_quantity > 0
                      AND (pb.expire_date IS NULL OR pb.expire_date >= CURDATE())) AS batch_count
            FROM product p
            LEFT JOIN product_category c ON c.id = p.category_id
            LEFT JOIN sys_user u ON u.id = p.producer_id
            LEFT JOIN farm_base b ON b.id = p.base_id
            <where>
                <if test="q.keyword != null and q.keyword != ''">
                    AND (p.product_name LIKE CONCAT('%', #{q.keyword}, '%')
                         OR p.spec LIKE CONCAT('%', #{q.keyword}, '%'))
                </if>
                <if test="q.categoryId != null">AND (p.category_id = #{q.categoryId} OR c.parent_id = #{q.categoryId})</if>
                <if test="q.status != null">AND p.status = #{q.status}</if>
                <if test="producerId != null">AND p.producer_id = #{producerId}</if>
            </where>
            ORDER BY
            <choose>
                <when test="q.sortBy == 'priceAsc'">p.price ASC</when>
                <when test="q.sortBy == 'priceDesc'">p.price DESC</when>
                <when test="q.sortBy == 'sales'">p.sales_count DESC</when>
                <otherwise>p.created_at DESC, p.id DESC</otherwise>
            </choose>
            </script>
            """)
    IPage<ProductVO> selectVoPage(IPage<ProductVO> page,
                                  @Param("q") ProductQuery query,
                                  @Param("producerId") Long producerId);

    @Select("""
            SELECT p.id, p.category_id, c.name AS category_name, p.product_name, p.spec, p.unit,
                   p.price, p.stock, p.sales_count, p.producer_id,
                   u.real_name AS merchant_name, u.org_name AS merchant_org,
                   p.base_id, b.base_name, p.cover_url, p.description, p.status, p.created_at,
                   (SELECT COUNT(*) FROM product_batch pb
                    WHERE pb.product_id = p.id
                      AND pb.status = 'NORMAL'
                      AND pb.remain_quantity > 0
                      AND (pb.expire_date IS NULL OR pb.expire_date >= CURDATE())) AS batch_count
            FROM product p
            LEFT JOIN product_category c ON c.id = p.category_id
            LEFT JOIN sys_user u ON u.id = p.producer_id
            LEFT JOIN farm_base b ON b.id = p.base_id
            WHERE p.id = #{id}
            """)
    ProductVO selectVoById(@Param("id") Long id);

    /**
     * 条件扣减库存：库存不足、数量非正时影响行数为 0，用于防超卖。
     * {@code #{qty} > 0} 是最后一道防线——服务层已校验，但负数一旦进入
     * {@code stock - qty} 会变成加库存，必须在 SQL 层拒绝。
     */
    @org.apache.ibatis.annotations.Update(
            "UPDATE product SET stock = stock - #{qty} WHERE id = #{id} AND stock >= #{qty} AND #{qty} > 0")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    /** 批次冻结/下架时扣减对应在售余量，库存下限归 0，保持 product.stock = Σ 可售批次余量 */
    @org.apache.ibatis.annotations.Update(
            "UPDATE product SET stock = GREATEST(0, stock - #{qty}) WHERE id = #{id} AND #{qty} > 0")
    int reduceStockFloorZero(@Param("id") Long id, @Param("qty") int qty);

    @org.apache.ibatis.annotations.Update(
            "UPDATE product SET stock = stock + #{qty} WHERE id = #{id} AND #{qty} > 0")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);

    @org.apache.ibatis.annotations.Update(
            "UPDATE product SET sales_count = sales_count + #{qty} WHERE id = #{id} AND #{qty} > 0")
    int increaseSales(@Param("id") Long id, @Param("qty") int qty);
}
