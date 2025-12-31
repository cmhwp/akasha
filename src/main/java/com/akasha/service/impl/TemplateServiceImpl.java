package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.CreateDocDTO;
import com.akasha.dto.CreateTemplateDTO;
import com.akasha.dto.UpdateTemplateDTO;
import com.akasha.entity.DocTemplate;
import com.akasha.entity.SysUser;
import com.akasha.mapper.DocTemplateMapper;
import com.akasha.mapper.SysUserMapper;
import com.akasha.service.DocumentService;
import com.akasha.service.MinioService;
import com.akasha.service.TemplateService;
import com.akasha.vo.DocumentVO;
import com.akasha.vo.TemplateContentVO;
import com.akasha.vo.TemplateVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TemplateServiceImpl implements TemplateService {

    private final DocTemplateMapper templateMapper;
    private final SysUserMapper userMapper;
    private final MinioService minioService;
    private final DocumentService documentService;

    @Override
    public List<TemplateVO> getTemplates(String category) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        boolean isAdmin = SecurityUtils.isAdmin();

        LambdaQueryWrapper<DocTemplate> query = new LambdaQueryWrapper<DocTemplate>()
                .eq(DocTemplate::getDeleted, 0)
                .orderByDesc(DocTemplate::getIsSystem)
                .orderByDesc(DocTemplate::getCreatedAt);

        if (category != null && !category.isEmpty()) {
            query.eq(DocTemplate::getCategory, category);
        }

        // Visible to normal users: approved templates + my templates.
        // Admin can see all.
        if (!isAdmin) {
            query.and(w -> w.eq(DocTemplate::getStatus, 2)
                    .or()
                    .eq(DocTemplate::getCreatedBy, currentUserId));
        }

        List<DocTemplate> templates = templateMapper.selectList(query);

        List<Long> creatorIds = templates.stream()
                .map(DocTemplate::getCreatedBy)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, SysUser> userMap = creatorIds.isEmpty() ? Map.of() :
                userMapper.selectBatchIds(creatorIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, u -> u));

        return templates.stream()
                .map(t -> convertToVO(t, userMap.get(t.getCreatedBy())))
                .collect(Collectors.toList());
    }

    @Override
    public TemplateContentVO getTemplateContent(Long templateId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        boolean isAdmin = SecurityUtils.isAdmin();
        DocTemplate template = getTemplateOrThrow(templateId);

        if (!isAdmin) {
            boolean canRead = template.isApproved() || (template.getCreatedBy() != null && template.getCreatedBy().equals(currentUserId));
            if (!canRead) {
                throw new BusinessException(ResultCode.FORBIDDEN, "无权查看该模板");
            }
        }

        TemplateContentVO vo = new TemplateContentVO();
        vo.setId(template.getId());
        vo.setName(template.getName());
        vo.setStatus(template.getStatus());
        vo.setCategory(template.getCategory());
        vo.setDescription(template.getDescription());
        vo.setCoverUrl(template.getCoverUrl());

        if (template.getContentKey() != null) {
            vo.setContent(minioService.getContent(template.getContentKey()));
        } else {
            vo.setContent("");
        }

        return vo;
    }

    @Override
    @Transactional
    public TemplateVO createTemplate(CreateTemplateDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        DocTemplate template = new DocTemplate();
        template.setName(dto.getName());
        template.setDescription(dto.getDescription());
        template.setCategory(dto.getCategory());
        template.setCoverUrl(dto.getCoverUrl());
        template.setIsSystem(0);
        // default: pending review
        template.setStatus(1);
        template.setApprovedBy(null);
        template.setApprovedAt(null);
        template.setRejectReason(null);
        template.setCreatedBy(currentUserId);
        template.setDeleted(0);

        // Upload content to MinIO
        String contentKey = "templates/" + UUID.randomUUID() + ".md";
        minioService.uploadContent(dto.getContent() != null ? dto.getContent() : "", contentKey);
        template.setContentKey(contentKey);

        templateMapper.insert(template);

        SysUser user = userMapper.selectById(currentUserId);
        return convertToVO(template, user);
    }

    @Override
    @Transactional
    public TemplateVO updateTemplate(Long templateId, UpdateTemplateDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        boolean isAdmin = SecurityUtils.isAdmin();

        DocTemplate template = getTemplateOrThrow(templateId);

        if (template.isSystemTemplate() && !isAdmin) {
            throw new BusinessException(ResultCode.FORBIDDEN, "不能编辑系统模板");
        }
        if (!isAdmin && (template.getCreatedBy() == null || !template.getCreatedBy().equals(currentUserId))) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能编辑自己的模板");
        }

        template.setName(dto.getName());
        template.setDescription(dto.getDescription());
        template.setCategory(dto.getCategory());
        template.setCoverUrl(dto.getCoverUrl());

        // Editing an approved user template requires re-review.
        if (!template.isSystemTemplate()) {
            template.setStatus(1);
            template.setApprovedBy(null);
            template.setApprovedAt(null);
            template.setRejectReason(null);
        }

        // Upload new content
        String contentKey = template.getContentKey();
        if (contentKey == null || contentKey.isBlank()) {
            contentKey = "templates/" + UUID.randomUUID() + ".md";
            template.setContentKey(contentKey);
        }
        minioService.uploadContent(dto.getContent() != null ? dto.getContent() : "", contentKey);

        templateMapper.updateById(template);
        SysUser user = userMapper.selectById(template.getCreatedBy());
        return convertToVO(template, user);
    }

    @Override
    @Transactional
    public DocumentVO createDocFromTemplate(Long templateId, Long kbId, Long parentCatalogId, String title) {
        DocTemplate template = getTemplateOrThrow(templateId);

        String content = "";
        if (template.getContentKey() != null) {
            content = minioService.getContent(template.getContentKey());
        }

        CreateDocDTO dto = new CreateDocDTO();
        dto.setKbId(kbId);
        dto.setTitle(title != null ? title : template.getName());
        dto.setParentCatalogId(parentCatalogId != null ? parentCatalogId : 0L);
        dto.setContent(content);

        return documentService.createDocument(dto);
    }

    @Override
    @Transactional
    public void deleteTemplate(Long templateId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        boolean isAdmin = SecurityUtils.isAdmin();

        DocTemplate template = getTemplateOrThrow(templateId);

        // Cannot delete system templates
        if (template.isSystemTemplate()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "不能删除系统模板");
        }

        // Only creator or admin can delete
        if (!isAdmin && !template.getCreatedBy().equals(currentUserId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能删除自己的模板");
        }

        template.setDeleted(1);
        templateMapper.updateById(template);
    }

    @Override
    @Transactional
    public void approveTemplate(Long templateId) {
        SecurityUtils.requireAdmin();
        Long adminId = SecurityUtils.getCurrentUserId();

        DocTemplate template = getTemplateOrThrow(templateId);
        if (template.isSystemTemplate()) {
            // system templates are always visible
            return;
        }

        templateMapper.update(null,
                new LambdaUpdateWrapper<DocTemplate>()
                        .eq(DocTemplate::getId, templateId)
                        .eq(DocTemplate::getDeleted, 0)
                        .set(DocTemplate::getStatus, 2)
                        .set(DocTemplate::getApprovedBy, adminId)
                        .set(DocTemplate::getApprovedAt, LocalDateTime.now())
                        .set(DocTemplate::getRejectReason, null)
        );
    }

    @Override
    @Transactional
    public void rejectTemplate(Long templateId, String reason) {
        SecurityUtils.requireAdmin();
        Long adminId = SecurityUtils.getCurrentUserId();

        DocTemplate template = getTemplateOrThrow(templateId);
        if (template.isSystemTemplate()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "系统模板不支持驳回");
        }

        templateMapper.update(null,
                new LambdaUpdateWrapper<DocTemplate>()
                        .eq(DocTemplate::getId, templateId)
                        .eq(DocTemplate::getDeleted, 0)
                        .set(DocTemplate::getStatus, 3)
                        .set(DocTemplate::getApprovedBy, adminId)
                        .set(DocTemplate::getApprovedAt, LocalDateTime.now())
                        .set(DocTemplate::getRejectReason, reason)
        );
    }

    private DocTemplate getTemplateOrThrow(Long templateId) {
        DocTemplate template = templateMapper.selectOne(
                new LambdaQueryWrapper<DocTemplate>()
                        .eq(DocTemplate::getId, templateId)
                        .eq(DocTemplate::getDeleted, 0)
        );
        if (template == null) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "模板不存在");
        }
        return template;
    }

    private TemplateVO convertToVO(DocTemplate template, SysUser creator) {
        TemplateVO vo = new TemplateVO();
        vo.setId(template.getId());
        vo.setName(template.getName());
        vo.setDescription(template.getDescription());
        vo.setCategory(template.getCategory());
        vo.setCoverUrl(template.getCoverUrl());
        vo.setIsSystem(template.isSystemTemplate());
        vo.setStatus(template.getStatus());
        vo.setApprovedBy(template.getApprovedBy());
        vo.setApprovedAt(template.getApprovedAt());
        vo.setRejectReason(template.getRejectReason());
        vo.setCreatedBy(template.getCreatedBy());
        vo.setCreatedAt(template.getCreatedAt());

        if (creator != null) {
            vo.setCreatorName(creator.getNickname() != null ? creator.getNickname() : creator.getUsername());
        }

        return vo;
    }
}
