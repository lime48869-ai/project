package com.agriorder.service;

import com.agriorder.dto.CartDTO;
import com.agriorder.vo.CartVO;

import java.util.List;

public interface CartService {

    List<CartVO> list();

    Long add(CartDTO dto);

    void updateQuantity(Long id, Integer quantity);

    void updateSelected(Long id, Integer selected);

    void selectAll(Integer selected);

    void remove(Long id);

    void clearSelected();
}
