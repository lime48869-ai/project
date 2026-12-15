package com.agriorder.service;

import com.agriorder.dto.CategoryDTO;
import com.agriorder.entity.ProductCategory;
import com.agriorder.vo.CategoryTreeVO;

import java.util.List;

public interface CategoryService {

    List<CategoryTreeVO> tree();

    List<ProductCategory> list();

    Long create(CategoryDTO dto);

    void update(CategoryDTO dto);

    void delete(Long id);
}
