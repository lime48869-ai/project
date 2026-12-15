package com.agriorder.service.impl;

import com.agriorder.common.PageQuery;
import com.agriorder.common.PageResult;
import com.agriorder.common.UserContext;
import com.agriorder.entity.SaleOrder;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.PaymentRecordMapper;
import com.agriorder.mapper.SaleOrderMapper;
import com.agriorder.service.PaymentService;
import com.agriorder.vo.PaymentVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRecordMapper paymentMapper;
    private final SaleOrderMapper orderMapper;

    @Override
    public PageResult<PaymentVO> page(PageQuery query, Long orderId, String type) {
        Long studentId = "STUDENT".equals(UserContext.getRole()) ? UserContext.getUserId() : null;
        Long merchantId = "MERCHANT".equals(UserContext.getRole()) ? UserContext.getUserId() : null;
        IPage<PaymentVO> page = paymentMapper.selectVoPage(
                new Page<>(query.getPageNum(), query.getPageSize()), studentId, merchantId, orderId, type);
        page.getRecords().forEach(this::fillTypeName);
        return PageResult.of(page);
    }

    @Override
    public List<PaymentVO> byOrder(Long orderId) {
        SaleOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BusinessException.notFound("订单不存在");
        }
        String role = UserContext.getRole();
        boolean allowed = "ADMIN".equals(role)
                || order.getStudentId().equals(UserContext.getUserId())
                || order.getMerchantId().equals(UserContext.getUserId());
        if (!allowed) {
            throw BusinessException.forbidden("无权查看该订单流水");
        }
        List<PaymentVO> list = paymentMapper.selectVoByOrderId(orderId);
        list.forEach(this::fillTypeName);
        return list;
    }

    private void fillTypeName(PaymentVO vo) {
        vo.setTypeName("PAY".equals(vo.getType()) ? "支付" : "退款");
    }
}
