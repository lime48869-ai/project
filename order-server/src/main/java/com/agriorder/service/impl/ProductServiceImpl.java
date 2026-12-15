package com.agriorder.service.impl;

import com.agriorder.common.PageResult;
import com.agriorder.common.UserContext;
import com.agriorder.dto.ProductDTO;
import com.agriorder.dto.ProductQuery;
import com.agriorder.entity.Product;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.ProductCategoryMapper;
import com.agriorder.mapper.ProductMapper;
import com.agriorder.service.ProductService;
import com.agriorder.vo.ProductVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;

    @Override
    public PageResult<ProductVO> page(ProductQuery query) {
        Long producerId = null;
        if ("MERCHANT".equals(UserContext.getRole()) || Boolean.TRUE.equals(query.getOnlyMine())) {
            producerId = UserContext.getUserId();
        }
        IPage<ProductVO> page = productMapper.selectVoPage(
                new Page<>(query.getPageNum(), query.getPageSize()), query, producerId);
        return PageResult.of(page);
    }

    @Override
    public ProductVO detail(Long id) {
        ProductVO vo = productMapper.selectVoById(id);
        if (vo == null) {
            throw BusinessException.notFound("商品不存在");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ProductDTO dto) {
        if (categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw BusinessException.badRequest("品类不存在");
        }
        Product p = new Product();
        p.setCategoryId(dto.getCategoryId());
        p.setProductName(dto.getProductName());
        p.setSpec(dto.getSpec());
        p.setUnit(dto.getUnit() == null || dto.getUnit().isBlank() ? "份" : dto.getUnit());
        p.setPrice(dto.getPrice());
        p.setStock(0);
        p.setSalesCount(0);
        p.setProducerId(UserContext.getUserId());
        p.setBaseId(dto.getBaseId());
        p.setCoverUrl(dto.getCoverUrl());
        p.setDescription(dto.getDescription());
        p.setStatus(dto.getStatus() == null ? 0 : dto.getStatus());
        productMapper.insert(p);
        log.info("新建商品: {} by {}", p.getProductName(), UserContext.getUserId());
        return p.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ProductDTO dto) {
        Product exists = requireOwned(id);
        Product p = new Product();
        p.setId(exists.getId());
        p.setCategoryId(dto.getCategoryId());
        p.setProductName(dto.getProductName());
        p.setSpec(dto.getSpec());
        p.setUnit(dto.getUnit());
        p.setPrice(dto.getPrice());
        p.setBaseId(dto.getBaseId());
        p.setCoverUrl(dto.getCoverUrl());
        p.setDescription(dto.getDescription());
        p.setStatus(dto.getStatus());
        productMapper.updateById(p);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireOwned(id);
        productMapper.deleteById(id);
        log.info("删除商品: id={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw BusinessException.badRequest("状态只能是 0（上架）或 1（下架）");
        }
        requireOwned(id);
        Product p = new Product();
        p.setId(id);
        p.setStatus(status);
        productMapper.updateById(p);
    }

    private Product requireOwned(Long id) {
        Product p = productMapper.selectById(id);
        if (p == null) {
            throw BusinessException.notFound("商品不存在");
        }
        if (!"ADMIN".equals(UserContext.getRole())
                && !p.getProducerId().equals(UserContext.getUserId())) {
            throw BusinessException.forbidden("只能操作本商户的商品");
        }
        return p;
    }
}
