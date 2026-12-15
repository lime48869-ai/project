package com.agriorder.service.impl;

import com.agriorder.dto.CategoryDTO;
import com.agriorder.entity.Product;
import com.agriorder.entity.ProductCategory;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.ProductCategoryMapper;
import com.agriorder.mapper.ProductMapper;
import com.agriorder.service.CategoryService;
import com.agriorder.vo.CategoryTreeVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final ProductCategoryMapper categoryMapper;
    private final ProductMapper productMapper;

    @Override
    public List<CategoryTreeVO> tree() {
        List<ProductCategory> all = categoryMapper.selectList(
                Wrappers.<ProductCategory>lambdaQuery().orderByAsc(ProductCategory::getSort));
        Map<Long, List<ProductCategory>> grouped = all.stream()
                .collect(Collectors.groupingBy(c -> c.getParentId() == null ? 0L : c.getParentId()));
        List<CategoryTreeVO> roots = new ArrayList<>();
        for (ProductCategory c : all) {
            boolean isRoot = c.getParentId() == null || c.getParentId() == 0
                    || all.stream().noneMatch(p -> p.getId().equals(c.getParentId()));
            if (isRoot) {
                roots.add(build(c, grouped));
            }
        }
        roots.sort(Comparator.comparing(v -> v.getSort() == null ? 0 : v.getSort()));
        return roots;
    }

    private CategoryTreeVO build(ProductCategory c, Map<Long, List<ProductCategory>> grouped) {
        CategoryTreeVO vo = new CategoryTreeVO();
        vo.setId(c.getId());
        vo.setName(c.getName());
        vo.setParentId(c.getParentId());
        vo.setSort(c.getSort());
        vo.setIcon(c.getIcon());
        grouped.getOrDefault(c.getId(), List.of()).stream()
                .sorted(Comparator.comparing(x -> x.getSort() == null ? 0 : x.getSort()))
                .forEach(child -> vo.getChildren().add(build(child, grouped)));
        return vo;
    }

    @Override
    public List<ProductCategory> list() {
        return categoryMapper.selectList(Wrappers.<ProductCategory>lambdaQuery()
                .orderByAsc(ProductCategory::getParentId).orderByAsc(ProductCategory::getSort));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CategoryDTO dto) {
        ProductCategory c = new ProductCategory();
        c.setName(dto.getName());
        c.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        c.setSort(dto.getSort() == null ? 0 : dto.getSort());
        c.setIcon(dto.getIcon());
        categoryMapper.insert(c);
        return c.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(CategoryDTO dto) {
        if (categoryMapper.selectById(dto.getId()) == null) {
            throw BusinessException.notFound("品类不存在");
        }
        if (dto.getId().equals(dto.getParentId())) {
            throw BusinessException.conflict("父级品类不能是自己");
        }
        ProductCategory c = new ProductCategory();
        c.setId(dto.getId());
        c.setName(dto.getName());
        c.setParentId(dto.getParentId());
        c.setSort(dto.getSort());
        c.setIcon(dto.getIcon());
        categoryMapper.updateById(c);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (categoryMapper.selectById(id) == null) {
            throw BusinessException.notFound("品类不存在");
        }
        if (categoryMapper.selectCount(Wrappers.<ProductCategory>lambdaQuery()
                .eq(ProductCategory::getParentId, id)) > 0) {
            throw BusinessException.conflict("该品类下还有子品类，请先删除子品类");
        }
        if (productMapper.selectCount(Wrappers.<Product>lambdaQuery()
                .eq(Product::getCategoryId, id)) > 0) {
            throw BusinessException.conflict("该品类下还有商品，无法删除");
        }
        categoryMapper.deleteById(id);
    }
}
