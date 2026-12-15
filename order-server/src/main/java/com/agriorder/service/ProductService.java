package com.agriorder.service;

import com.agriorder.common.PageResult;
import com.agriorder.dto.ProductDTO;
import com.agriorder.dto.ProductQuery;
import com.agriorder.vo.ProductVO;

public interface ProductService {

    PageResult<ProductVO> page(ProductQuery query);

    ProductVO detail(Long id);

    Long create(ProductDTO dto);

    void update(Long id, ProductDTO dto);

    void delete(Long id);

    void updateStatus(Long id, Integer status);
}
