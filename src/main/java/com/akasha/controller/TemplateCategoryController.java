package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.UpsertTemplateCategoryDTO;
import com.akasha.entity.TemplateCategory;
import com.akasha.mapper.TemplateCategoryMapper;
import com.akasha.vo.TemplateCategoryVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class TemplateCategoryController {

    private final TemplateCategoryMapper categoryMapper;

    @GetMapping("/api/template-categories")
    public Result<List<TemplateCategoryVO>> list() {
        // Ensure authenticated
        SecurityUtils.getCurrentUserId();
        List<TemplateCategory> list = categoryMapper.selectList(
                new LambdaQueryWrapper<TemplateCategory>()
                        .eq(TemplateCategory::getDeleted, 0)
                        .orderByAsc(TemplateCategory::getSortOrder)
                        .orderByAsc(TemplateCategory::getId)
        );
        return Result.success(list.stream().map(TemplateCategoryController::toVO).collect(Collectors.toList()));
    }

    @PostMapping("/api/admin/template-categories")
    public Result<TemplateCategoryVO> create(@Valid @RequestBody UpsertTemplateCategoryDTO dto) {
        SecurityUtils.requireAdmin();
        Long userId = SecurityUtils.getCurrentUserId();
        TemplateCategory c = new TemplateCategory();
        c.setName(dto.getName());
        c.setDescription(dto.getDescription());
        c.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        c.setCreatedBy(userId);
        c.setDeleted(0);
        categoryMapper.insert(c);
        return Result.success(toVO(c));
    }

    @PutMapping("/api/admin/template-categories/{id}")
    public Result<TemplateCategoryVO> update(@PathVariable Long id, @Valid @RequestBody UpsertTemplateCategoryDTO dto) {
        SecurityUtils.requireAdmin();
        TemplateCategory c = categoryMapper.selectById(id);
        if (c == null || (c.getDeleted() != null && c.getDeleted() == 1)) {
            return Result.success(null);
        }
        c.setName(dto.getName());
        c.setDescription(dto.getDescription());
        c.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        categoryMapper.updateById(c);
        return Result.success(toVO(c));
    }

    @DeleteMapping("/api/admin/template-categories/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        SecurityUtils.requireAdmin();
        TemplateCategory c = categoryMapper.selectById(id);
        if (c != null) {
            c.setDeleted(1);
            categoryMapper.updateById(c);
        }
        return Result.success();
    }

    private static TemplateCategoryVO toVO(TemplateCategory c) {
        TemplateCategoryVO vo = new TemplateCategoryVO();
        vo.setId(c.getId());
        vo.setName(c.getName());
        vo.setDescription(c.getDescription());
        vo.setSortOrder(c.getSortOrder());
        vo.setCreatedBy(c.getCreatedBy());
        vo.setCreatedAt(c.getCreatedAt());
        return vo;
    }
}

