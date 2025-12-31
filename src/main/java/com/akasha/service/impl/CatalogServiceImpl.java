package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.CreateCatalogDTO;
import com.akasha.dto.MoveCatalogDTO;
import com.akasha.dto.UpdateCatalogDTO;
import com.akasha.entity.Catalog;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.CatalogMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.service.CatalogService;
import com.akasha.vo.CatalogVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

    private final CatalogMapper catalogMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMemberMapper teamMemberMapper;

    @Override
    public List<CatalogVO> getCatalogTree(Long kbId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        checkKbAccess(kbId, currentUserId);

        List<Catalog> allCatalogs = catalogMapper.selectList(
                new LambdaQueryWrapper<Catalog>()
                        .eq(Catalog::getKbId, kbId)
                        .eq(Catalog::getDeleted, 0)
                        .orderByAsc(Catalog::getSortOrder)
                        .orderByAsc(Catalog::getId)
        );

        return buildTree(allCatalogs, 0L);
    }

    @Override
    @Transactional
    public CatalogVO createCatalog(Long kbId, CreateCatalogDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        TeamMember member = checkKbAccess(kbId, currentUserId);

        if (!member.canEditContent()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        // Check parent exists if not root
        if (dto.getParentId() != null && dto.getParentId() > 0) {
            Catalog parent = catalogMapper.selectOne(
                    new LambdaQueryWrapper<Catalog>()
                            .eq(Catalog::getId, dto.getParentId())
                            .eq(Catalog::getKbId, kbId)
                            .eq(Catalog::getDeleted, 0)
            );
            if (parent == null) {
                throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "父目录不存在");
            }
            if (!parent.isDirectory()) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能在文档下创建子节点");
            }
        }

        Catalog catalog = new Catalog();
        catalog.setKbId(kbId);
        catalog.setParentId(dto.getParentId() != null ? dto.getParentId() : 0L);
        catalog.setName(dto.getName());
        catalog.setType(dto.getType());
        catalog.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        catalog.setDeleted(0);
        catalogMapper.insert(catalog);

        return convertToVO(catalog);
    }

    @Override
    @Transactional
    public CatalogVO updateCatalog(Long catalogId, UpdateCatalogDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Catalog catalog = getCatalogOrThrow(catalogId);
        TeamMember member = checkKbAccess(catalog.getKbId(), currentUserId);

        if (!member.canEditContent()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        if (dto.getName() != null) {
            catalog.setName(dto.getName());
        }
        if (dto.getSortOrder() != null) {
            catalog.setSortOrder(dto.getSortOrder());
        }

        catalogMapper.updateById(catalog);
        return convertToVO(catalog);
    }

    @Override
    @Transactional
    public void deleteCatalog(Long catalogId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Catalog catalog = getCatalogOrThrow(catalogId);
        TeamMember member = checkKbAccess(catalog.getKbId(), currentUserId);

        if (!member.canEditContent()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        // Delete catalog and all children recursively
        deleteRecursively(catalog);
    }

    @Override
    @Transactional
    public CatalogVO moveCatalog(Long catalogId, MoveCatalogDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Catalog catalog = getCatalogOrThrow(catalogId);
        TeamMember member = checkKbAccess(catalog.getKbId(), currentUserId);

        if (!member.canEditContent()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        // Check target parent exists if not root
        if (dto.getTargetParentId() > 0) {
            Catalog targetParent = catalogMapper.selectOne(
                    new LambdaQueryWrapper<Catalog>()
                            .eq(Catalog::getId, dto.getTargetParentId())
                            .eq(Catalog::getKbId, catalog.getKbId())
                            .eq(Catalog::getDeleted, 0)
            );
            if (targetParent == null) {
                throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "目标目录不存在");
            }
            if (!targetParent.isDirectory()) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能移动到文档下");
            }

            // Check not moving to descendant
            if (isDescendant(catalog.getId(), dto.getTargetParentId())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能移动到自身子目录下");
            }
        }

        catalog.setParentId(dto.getTargetParentId());
        if (dto.getSortOrder() != null) {
            catalog.setSortOrder(dto.getSortOrder());
        }

        catalogMapper.updateById(catalog);
        return convertToVO(catalog);
    }

    @Override
    @Transactional
    public void batchSort(Long kbId, List<Long> catalogIds) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        TeamMember member = checkKbAccess(kbId, currentUserId);

        if (!member.canEditContent()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        for (int i = 0; i < catalogIds.size(); i++) {
            Catalog catalog = catalogMapper.selectById(catalogIds.get(i));
            if (catalog != null && catalog.getKbId().equals(kbId)) {
                catalog.setSortOrder(i);
                catalogMapper.updateById(catalog);
            }
        }
    }

    private List<CatalogVO> buildTree(List<Catalog> allCatalogs, Long parentId) {
        Map<Long, List<Catalog>> childrenMap = allCatalogs.stream()
                .collect(Collectors.groupingBy(Catalog::getParentId));

        return buildTreeRecursive(childrenMap, parentId);
    }

    private List<CatalogVO> buildTreeRecursive(Map<Long, List<Catalog>> childrenMap, Long parentId) {
        List<Catalog> children = childrenMap.getOrDefault(parentId, new ArrayList<>());
        return children.stream()
                .map(catalog -> {
                    CatalogVO vo = convertToVO(catalog);
                    vo.setChildren(buildTreeRecursive(childrenMap, catalog.getId()));
                    return vo;
                })
                .collect(Collectors.toList());
    }

    private void deleteRecursively(Catalog catalog) {
        // Delete children first
        List<Catalog> children = catalogMapper.selectList(
                new LambdaQueryWrapper<Catalog>()
                        .eq(Catalog::getParentId, catalog.getId())
                        .eq(Catalog::getDeleted, 0)
        );
        for (Catalog child : children) {
            deleteRecursively(child);
        }

        // Soft delete current
        catalog.setDeleted(1);
        catalogMapper.updateById(catalog);
    }

    private boolean isDescendant(Long ancestorId, Long descendantId) {
        if (ancestorId.equals(descendantId)) {
            return true;
        }

        Catalog catalog = catalogMapper.selectById(descendantId);
        if (catalog == null || catalog.getParentId() == 0) {
            return false;
        }

        return isDescendant(ancestorId, catalog.getParentId());
    }

    private TeamMember checkKbAccess(Long kbId, Long userId) {
        KnowledgeBase kb = kbMapper.selectOne(
                new LambdaQueryWrapper<KnowledgeBase>()
                        .eq(KnowledgeBase::getId, kbId)
                        .eq(KnowledgeBase::getDeleted, 0)
        );
        if (kb == null) {
            throw new BusinessException(ResultCode.KB_NOT_FOUND);
        }

        TeamMember member = teamMemberMapper.selectOne(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, kb.getTeamId())
                        .eq(TeamMember::getUserId, userId)
        );
        if (member == null) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }

        // Enforce KB visibility: private KB is only accessible by KB creator or team admin/owner
        if (kb.isPrivate() && (kb.getCreatedBy() == null || !kb.getCreatedBy().equals(userId)) && !member.isAdmin()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        return member;
    }

    private Catalog getCatalogOrThrow(Long catalogId) {
        Catalog catalog = catalogMapper.selectOne(
                new LambdaQueryWrapper<Catalog>()
                        .eq(Catalog::getId, catalogId)
                        .eq(Catalog::getDeleted, 0)
        );
        if (catalog == null) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "目录不存在");
        }
        return catalog;
    }

    private CatalogVO convertToVO(Catalog catalog) {
        CatalogVO vo = new CatalogVO();
        BeanUtils.copyProperties(catalog, vo);
        return vo;
    }
}
