package com.agriorder.mapper;

import com.agriorder.entity.ProductReview;
import com.agriorder.vo.ReviewVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ProductReviewMapper extends BaseMapper<ProductReview> {

    /**
     * 商品评价（公开）：匿名评价不返回 student_id，姓名显示「匿名用户」；
     * 实名评价优先显示平台昵称，昵称为空回落真实姓名。
     */
    @Select("""
            SELECT r.id, r.order_id, o.order_no, r.product_id, p.product_name,
                   CASE WHEN r.anonymous = 1 THEN NULL ELSE r.student_id END AS student_id,
                   CASE WHEN r.anonymous = 1 THEN '匿名用户'
                        ELSE IFNULL(NULLIF(s.nickname, ''), s.real_name) END AS student_name,
                   r.anonymous, r.score, r.content, r.image_urls, r.created_at
            FROM product_review r
            LEFT JOIN sale_order o ON o.id = r.order_id
            LEFT JOIN product p ON p.id = r.product_id
            LEFT JOIN sys_user s ON s.id = r.student_id
            WHERE r.product_id = #{productId}
            ORDER BY r.created_at DESC
            """)
    List<ReviewVO> selectVoByProduct(@Param("productId") Long productId);

    /** 我的评价：本人可见真实昵称与匿名标记 */
    @Select("""
            SELECT r.id, r.order_id, o.order_no, r.product_id, p.product_name,
                   r.student_id,
                   IFNULL(NULLIF(s.nickname, ''), s.real_name) AS student_name,
                   r.anonymous, r.score, r.content, r.image_urls, r.created_at
            FROM product_review r
            LEFT JOIN sale_order o ON o.id = r.order_id
            LEFT JOIN product p ON p.id = r.product_id
            LEFT JOIN sys_user s ON s.id = r.student_id
            WHERE r.student_id = #{studentId}
            ORDER BY r.created_at DESC
            """)
    List<ReviewVO> selectVoByStudent(@Param("studentId") Long studentId);
}
