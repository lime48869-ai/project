package com.agriorder.service.impl;

import com.agriorder.common.OrderStatus;
import com.agriorder.common.UserContext;
import com.agriorder.dto.ReviewDTO;
import com.agriorder.entity.ProductReview;
import com.agriorder.entity.SaleOrder;
import com.agriorder.entity.SaleOrderItem;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.ProductReviewMapper;
import com.agriorder.mapper.SaleOrderItemMapper;
import com.agriorder.mapper.SaleOrderMapper;
import com.agriorder.service.ReviewService;
import com.agriorder.vo.ReviewVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ProductReviewMapper reviewMapper;
    private final SaleOrderMapper orderMapper;
    private final SaleOrderItemMapper itemMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(ReviewDTO dto) {
        SaleOrder order = orderMapper.selectById(dto.getOrderId());
        if (order == null) {
            throw BusinessException.notFound("订单不存在");
        }
        if (!order.getStudentId().equals(UserContext.getUserId())) {
            throw BusinessException.forbidden("只能评价自己的订单");
        }
        if (!OrderStatus.SIGNED.getCode().equals(order.getStatus())) {
            throw BusinessException.conflict("订单签收后才能评价");
        }
        long itemCount = itemMapper.selectCount(Wrappers.<SaleOrderItem>lambdaQuery()
                .eq(SaleOrderItem::getOrderId, dto.getOrderId())
                .eq(SaleOrderItem::getProductId, dto.getProductId()));
        if (itemCount == 0) {
            throw BusinessException.badRequest("该订单不包含此商品");
        }
        long reviewed = reviewMapper.selectCount(Wrappers.<ProductReview>lambdaQuery()
                .eq(ProductReview::getOrderId, dto.getOrderId())
                .eq(ProductReview::getProductId, dto.getProductId()));
        if (reviewed > 0) {
            throw BusinessException.conflict("该商品已评价");
        }
        ProductReview review = new ProductReview();
        review.setOrderId(dto.getOrderId());
        review.setProductId(dto.getProductId());
        review.setStudentId(UserContext.getUserId());
        review.setAnonymous(Boolean.TRUE.equals(dto.getAnonymous()) ? 1 : 0);
        review.setScore(dto.getScore());
        review.setContent(dto.getContent());
        review.setImageUrls(dto.getImageUrls());
        reviewMapper.insert(review);
        log.info("新增评价: order={}, product={}, score={}", dto.getOrderId(), dto.getProductId(), dto.getScore());
    }

    @Override
    public List<ReviewVO> byProduct(Long productId) {
        return reviewMapper.selectVoByProduct(productId);
    }

    @Override
    public List<ReviewVO> my() {
        return reviewMapper.selectVoByStudent(UserContext.getUserId());
    }
}
