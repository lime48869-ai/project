package com.agriorder.service;

import com.agriorder.dto.ReviewDTO;
import com.agriorder.vo.ReviewVO;

import java.util.List;

public interface ReviewService {

    void create(ReviewDTO dto);

    List<ReviewVO> byProduct(Long productId);

    List<ReviewVO> my();
}
