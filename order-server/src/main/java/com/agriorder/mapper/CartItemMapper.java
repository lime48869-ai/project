package com.agriorder.mapper;

import com.agriorder.entity.CartItem;
import com.agriorder.vo.CartVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CartItemMapper extends BaseMapper<CartItem> {

    @Select("""
            SELECT ci.id, ci.product_id, p.product_name, p.spec, p.unit, p.cover_url,
                   p.price, p.stock, ci.quantity, ROUND(p.price * ci.quantity, 2) AS subtotal,
                   ci.selected, p.producer_id AS merchant_id, u.org_name AS merchant_name,
                   (p.status = 0 AND p.stock > 0) AS available
            FROM cart_item ci
            JOIN product p ON p.id = ci.product_id
            LEFT JOIN sys_user u ON u.id = p.producer_id
            WHERE ci.student_id = #{studentId}
            ORDER BY ci.created_at DESC
            """)
    List<CartVO> selectCartVO(@Param("studentId") Long studentId);
}
