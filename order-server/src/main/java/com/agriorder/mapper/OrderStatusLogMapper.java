package com.agriorder.mapper;

import com.agriorder.entity.OrderStatusLog;
import com.agriorder.vo.StatusLogVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface OrderStatusLogMapper extends BaseMapper<OrderStatusLog> {

    @Select("""
            SELECT l.id, l.from_status, l.to_status, l.action, l.remark,
                   l.operator_id, u.real_name AS operator_name, u.role AS operator_role,
                   l.created_at
            FROM order_status_log l
            LEFT JOIN sys_user u ON u.id = l.operator_id
            WHERE l.order_id = #{orderId}
            ORDER BY l.created_at ASC, l.id ASC
            """)
    List<StatusLogVO> selectVoByOrderId(@Param("orderId") Long orderId);
}
