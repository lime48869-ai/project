package com.agriorder.service;

import com.agriorder.common.PageResult;
import com.agriorder.dto.InboundDTO;
import com.agriorder.vo.BatchVO;

import java.util.List;

public interface BatchService {

    /** 按溯源码入库（可选校验溯源平台） */
    Long inbound(InboundDTO dto);

    PageResult<BatchVO> page(int pageNum, int pageSize, String keyword, Long productId, String status);

    List<BatchVO> availableByProduct(Long productId);

    void updateStatus(Long id, String status);

    /**
     * 召回对账：逐条核对在售批次的溯源状态，把已召回批次在本系统冻结为下架。
     * 返回被冻结的批次数。溯源不可用的批次跳过，不因通道故障误冻结库存。
     */
    int syncRecalledBatches(int limit);
}
