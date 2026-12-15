package com.agriorder.service;

import com.agriorder.common.PageQuery;
import com.agriorder.common.PageResult;
import com.agriorder.vo.PaymentVO;

import java.util.List;

public interface PaymentService {

    PageResult<PaymentVO> page(PageQuery query, Long orderId, String type);

    List<PaymentVO> byOrder(Long orderId);
}
