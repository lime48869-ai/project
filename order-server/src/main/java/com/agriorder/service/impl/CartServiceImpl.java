package com.agriorder.service.impl;

import com.agriorder.common.UserContext;
import com.agriorder.dto.CartDTO;
import com.agriorder.dto.OrderCreateDTO;
import com.agriorder.entity.CartItem;
import com.agriorder.entity.Product;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.CartItemMapper;
import com.agriorder.mapper.ProductMapper;
import com.agriorder.service.CartService;
import com.agriorder.vo.CartVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartItemMapper cartMapper;
    private final ProductMapper productMapper;

    @Override
    public List<CartVO> list() {
        return cartMapper.selectCartVO(UserContext.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(CartDTO dto) {
        Product product = productMapper.selectById(dto.getProductId());
        if (product == null) {
            throw BusinessException.notFound("商品不存在");
        }
        if (product.getStatus() != null && product.getStatus() == 1) {
            throw BusinessException.conflict("商品已下架");
        }
        if (product.getStock() == null || product.getStock() <= 0) {
            throw BusinessException.conflict("商品暂时缺货");
        }

        Long studentId = UserContext.getUserId();
        // 可加入上限 = min(库存, 单品业务上限)，避免 int 相加溢出或加入超大数量
        int maxAddable = Math.min(
                product.getStock() == null ? 0 : product.getStock(),
                OrderCreateDTO.MAX_ITEM_QUANTITY);
        CartItem exists = cartMapper.selectOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getStudentId, studentId)
                .eq(CartItem::getProductId, dto.getProductId()));
        if (exists != null) {
            // 用 long 求和后再收敛，避免 int 溢出成负数
            long sum = (long) (exists.getQuantity() == null ? 0 : exists.getQuantity())
                    + dto.getQuantity();
            int qty = (int) Math.min(sum, maxAddable);
            CartItem update = new CartItem();
            update.setId(exists.getId());
            update.setQuantity(qty);
            update.setSelected(1);
            cartMapper.updateById(update);
            return exists.getId();
        }
        CartItem item = new CartItem();
        item.setStudentId(studentId);
        item.setProductId(dto.getProductId());
        item.setQuantity(Math.min(dto.getQuantity(), maxAddable));
        item.setSelected(1);
        cartMapper.insert(item);
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateQuantity(Long id, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw BusinessException.badRequest("数量至少为 1");
        }
        if (quantity > OrderCreateDTO.MAX_ITEM_QUANTITY) {
            throw BusinessException.badRequest(
                    "单个商品购买数量不能超过 " + OrderCreateDTO.MAX_ITEM_QUANTITY);
        }
        CartItem item = requireOwn(id);
        Product product = productMapper.selectById(item.getProductId());
        int stock = product == null || product.getStock() == null ? 0 : product.getStock();
        if (quantity > stock) {
            throw BusinessException.conflict("库存不足，当前可购 " + stock + " 件");
        }
        CartItem update = new CartItem();
        update.setId(id);
        update.setQuantity(quantity);
        cartMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSelected(Long id, Integer selected) {
        requireOwn(id);
        CartItem update = new CartItem();
        update.setId(id);
        update.setSelected(selected != null && selected == 1 ? 1 : 0);
        cartMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectAll(Integer selected) {
        CartItem update = new CartItem();
        update.setSelected(selected != null && selected == 1 ? 1 : 0);
        cartMapper.update(update, Wrappers.<CartItem>lambdaUpdate()
                .eq(CartItem::getStudentId, UserContext.getUserId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        requireOwn(id);
        cartMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearSelected() {
        cartMapper.delete(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getStudentId, UserContext.getUserId())
                .eq(CartItem::getSelected, 1));
    }

    private CartItem requireOwn(Long id) {
        CartItem item = cartMapper.selectById(id);
        if (item == null) {
            throw BusinessException.notFound("购物车条目不存在");
        }
        if (!item.getStudentId().equals(UserContext.getUserId())) {
            throw BusinessException.forbidden("无权操作他人购物车");
        }
        return item;
    }
}
