package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.audit.AuditAction;
import com.akasha.dto.CreateDocDTO;
import com.akasha.dto.SaveDraftDTO;
import com.akasha.entity.*;
import com.akasha.event.DocDeleteEvent;
import com.akasha.event.DocPublishEvent;
import com.akasha.event.DocUpdateEvent;
import com.akasha.mapper.*;
import com.akasha.service.AuditLogService;
import com.akasha.service.DocumentService;
import com.akasha.service.MinioService;
import com.akasha.vo.AttachmentVO;
import com.akasha.vo.DocumentContentVO;
import com.akasha.vo.DocumentVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentMapper documentMapper;
    private final AttachmentMapper attachmentMapper;
    private final CatalogMapper catalogMapper;
    private final DocPermissionMapper docPermissionMapper;
    private final DocCommentMapper commentMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final SysUserMapper userMapper;
    private final MinioService minioService;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public DocumentVO createDocument(CreateDocDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        TeamMember member = checkKbAccess(dto.getKbId(), currentUserId);

        if (!member.canEditContent()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        // Create document
        Document doc = new Document();
        doc.setKbId(dto.getKbId());
        doc.setTitle(dto.getTitle());
        doc.setStatus(Document.STATUS_DRAFT);
        doc.setCollabMode(Document.COLLAB_HTTP);
        doc.setVersion(1);
        doc.setWordCount(0);
        doc.setCreatedBy(currentUserId);
        doc.setDeleted(0);

        // Upload initial content to MinIO
        String contentKey = "docs/" + UUID.randomUUID() + "/draft.md";
        minioService.uploadContent(dto.getContent() != null ? dto.getContent() : "", contentKey);
        doc.setDraftContentKey(contentKey);
        doc.setDraftUpdatedAt(LocalDateTime.now());
        doc.setDraftUpdatedBy(currentUserId);

        documentMapper.insert(doc);

        // Creator gets manage permission by default (others default to read-only unless explicitly granted)
        DocPermission creatorPerm = new DocPermission();
        creatorPerm.setDocId(doc.getId());
        creatorPerm.setUserId(currentUserId);
        creatorPerm.setPermission(DocPermission.PERMISSION_MANAGE);
        creatorPerm.setInvitedBy(currentUserId);
        creatorPerm.setCreatedAt(LocalDateTime.now());
        docPermissionMapper.insert(creatorPerm);

        // Create catalog entry
        Catalog catalog = new Catalog();
        catalog.setKbId(dto.getKbId());
        catalog.setParentId(dto.getParentCatalogId() != null ? dto.getParentCatalogId() : 0L);
        catalog.setName(dto.getTitle());
        catalog.setType(Catalog.TYPE_DOCUMENT);
        catalog.setDocId(doc.getId());
        catalog.setSortOrder(0);
        catalog.setDeleted(0);
        catalogMapper.insert(catalog);

        // Index draft immediately for search.
        eventPublisher.publishEvent(new DocUpdateEvent(this, doc.getId()));
        return convertToVO(doc);
    }

    @Override
    public DocumentVO getDocumentById(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        checkKbAccess(doc.getKbId(), currentUserId);
        return convertToVO(doc);
    }

    @Override
    public DocumentContentVO getDraftContent(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        TeamMember member = checkKbAccess(doc.getKbId(), currentUserId);
        requireDocEdit(doc, member, currentUserId);

        DocumentContentVO vo = new DocumentContentVO();
        vo.setId(doc.getId());
        vo.setTitle(doc.getTitle());
        vo.setVersion(doc.getVersion());
        vo.setStatus(doc.getStatus());
        vo.setCollabMode(doc.getCollabMode());

        if (doc.getDraftContentKey() != null) {
            vo.setContent(minioService.getContent(doc.getDraftContentKey()));
        } else {
            vo.setContent("");
        }

        return vo;
    }

    @Override
    public DocumentContentVO getPublishedContent(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        checkKbAccess(doc.getKbId(), currentUserId);

        if (!doc.isPublished() || doc.getPublishedContentKey() == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND, "文档尚未发布");
        }

        DocumentContentVO vo = new DocumentContentVO();
        vo.setId(doc.getId());
        vo.setTitle(doc.getTitle());
        vo.setVersion(doc.getVersion());
        vo.setStatus(doc.getStatus());
        vo.setCollabMode(doc.getCollabMode());
        vo.setContent(minioService.getContent(doc.getPublishedContentKey()));

        return vo;
    }

    @Override
    @Transactional
    public DocumentVO saveDraft(Long docId, SaveDraftDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        TeamMember member = checkKbAccess(doc.getKbId(), currentUserId);

        requireDocEdit(doc, member, currentUserId);

        // Optimistic lock check
        if (!doc.getVersion().equals(dto.getVersion())) {
            throw new BusinessException(ResultCode.DOC_VERSION_CONFLICT);
        }

        // Update title if provided
        if (dto.getTitle() != null) {
            doc.setTitle(dto.getTitle());
            // Update catalog name as well
            catalogMapper.update(null,
                    new LambdaUpdateWrapper<Catalog>()
                            .eq(Catalog::getDocId, docId)
                            .eq(Catalog::getDeleted, 0)
                            .set(Catalog::getName, dto.getTitle())
            );
        }

        // Upload new content
        if (dto.getContent() != null) {
            String contentKey = doc.getDraftContentKey();
            if (contentKey == null) {
                contentKey = "docs/" + UUID.randomUUID() + "/draft.md";
            }
            minioService.uploadContent(dto.getContent(), contentKey);
            doc.setDraftContentKey(contentKey);
            doc.setWordCount(dto.getContent().length());
        }

        doc.setDraftUpdatedAt(LocalDateTime.now());
        doc.setDraftUpdatedBy(currentUserId);

        documentMapper.updateById(doc);
        // Index latest draft for search.
        eventPublisher.publishEvent(new DocUpdateEvent(this, docId));
        return convertToVO(doc);
    }

    @Override
    @Transactional
    public DocumentVO publishDocument(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        TeamMember member = checkKbAccess(doc.getKbId(), currentUserId);

        requireDocManage(doc, member, currentUserId);

        // Copy draft content to published
        if (doc.getDraftContentKey() != null) {
            String draftContent = minioService.getContent(doc.getDraftContentKey());
            String publishedKey = "docs/" + doc.getId() + "/published.md";
            minioService.uploadContent(draftContent, publishedKey);
            doc.setPublishedContentKey(publishedKey);
        }

        doc.setStatus(Document.STATUS_PUBLISHED);
        doc.setPublishedAt(LocalDateTime.now());
        doc.setPublishedBy(currentUserId);

        documentMapper.updateById(doc);

        // Publish event for ES sync
        eventPublisher.publishEvent(new DocPublishEvent(this, docId));

        KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
        if (kb != null) {
            auditLogService.record(kb.getTeamId(), doc.getKbId(), docId, AuditAction.DOC_PUBLISH, null, null);
        }

        return convertToVO(doc);
    }

    @Override
    @Transactional
    public void deleteDocument(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        TeamMember member = checkKbAccess(doc.getKbId(), currentUserId);

        requireDocManage(doc, member, currentUserId);

        // Soft delete document
        doc.setDeleted(1);
        documentMapper.updateById(doc);

        // Soft delete catalog entry
        catalogMapper.update(null,
                new LambdaUpdateWrapper<Catalog>()
                        .eq(Catalog::getDocId, docId)
                        .set(Catalog::getDeleted, 1)
        );

        // Publish event for ES sync
        eventPublisher.publishEvent(new DocDeleteEvent(this, docId));

        KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
        if (kb != null) {
            auditLogService.record(kb.getTeamId(), doc.getKbId(), docId, AuditAction.DOC_DELETE, null, null);
        }
    }

    @Override
    public List<DocumentVO> listDeletedDocuments(Long kbId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        TeamMember member = checkKbAccess(kbId, currentUserId);
        if (!member.canEditContent()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getKbId, kbId)
                        .eq(Document::getDeleted, 1)
                        .orderByDesc(Document::getUpdatedAt)
        );
        return docs.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void restoreDocument(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getAnyDocOrThrow(docId);
        TeamMember member = checkKbAccess(doc.getKbId(), currentUserId);
        requireDocManage(doc, member, currentUserId);

        if (doc.getDeleted() == null || doc.getDeleted() == 0) {
            return;
        }

        documentMapper.update(null,
                new LambdaUpdateWrapper<Document>()
                        .eq(Document::getId, docId)
                        .set(Document::getDeleted, 0)
        );

        catalogMapper.update(null,
                new LambdaUpdateWrapper<Catalog>()
                        .eq(Catalog::getDocId, docId)
                        .set(Catalog::getDeleted, 0)
        );

        // Re-index
        eventPublisher.publishEvent(new DocUpdateEvent(this, docId));

        KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
        if (kb != null) {
            auditLogService.record(kb.getTeamId(), doc.getKbId(), docId, AuditAction.DOC_RESTORE, null, null);
        }
    }

    @Override
    @Transactional
    public void purgeDocument(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getAnyDocOrThrow(docId);
        TeamMember member = checkKbAccess(doc.getKbId(), currentUserId);
        requireDocManage(doc, member, currentUserId);

        KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
        if (kb == null) {
            throw new BusinessException(ResultCode.KB_NOT_FOUND);
        }

        // Only allow purging from trash
        if (doc.getDeleted() == null || doc.getDeleted() == 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "只能彻底删除回收站中的文档");
        }

        // Delete attachments + objects
        List<Attachment> attachments = attachmentMapper.selectList(
                new LambdaQueryWrapper<Attachment>()
                        .eq(Attachment::getDocId, docId)
        );
        for (Attachment a : attachments) {
            if (a.getMinioKey() != null) {
                minioService.deleteFile(a.getMinioKey());
            }
        }
        attachmentMapper.delete(new LambdaQueryWrapper<Attachment>().eq(Attachment::getDocId, docId));

        // Delete doc content objects
        if (doc.getDraftContentKey() != null) {
            minioService.deleteFile(doc.getDraftContentKey());
        }
        if (doc.getPublishedContentKey() != null) {
            minioService.deleteFile(doc.getPublishedContentKey());
        }

        // Delete permissions
        docPermissionMapper.delete(new LambdaQueryWrapper<DocPermission>().eq(DocPermission::getDocId, docId));

        // Delete comments
        commentMapper.delete(new LambdaQueryWrapper<DocComment>().eq(DocComment::getDocId, docId));

        // Delete catalog references (including soft-deleted ones)
        catalogMapper.delete(new LambdaQueryWrapper<Catalog>().eq(Catalog::getDocId, docId));

        // Delete doc row
        documentMapper.deleteById(docId);

        // Ensure search index removed
        eventPublisher.publishEvent(new DocDeleteEvent(this, docId));

        auditLogService.record(kb.getTeamId(), doc.getKbId(), docId, AuditAction.DOC_PURGE, null, null);
    }

    @Override
    public List<AttachmentVO> getAttachments(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        checkKbAccess(doc.getKbId(), currentUserId);

        List<Attachment> attachments = attachmentMapper.selectList(
                new LambdaQueryWrapper<Attachment>()
                        .eq(Attachment::getDocId, docId)
                        .orderByDesc(Attachment::getCreatedAt)
        );

        return attachments.stream()
                .map(this::convertToAttachmentVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AttachmentVO uploadAttachment(Long docId, MultipartFile file) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        TeamMember member = checkKbAccess(doc.getKbId(), currentUserId);

        requireDocEdit(doc, member, currentUserId);

        String key = minioService.uploadFile(file, "attachments/" + docId);

        Attachment attachment = new Attachment();
        attachment.setDocId(docId);
        attachment.setFilename(file.getOriginalFilename());
        attachment.setMinioKey(key);
        attachment.setFileSize(file.getSize());
        attachment.setMimeType(file.getContentType());
        attachment.setCreatedBy(currentUserId);
        attachment.setCreatedAt(LocalDateTime.now());
        attachmentMapper.insert(attachment);

        return convertToAttachmentVO(attachment);
    }

    @Override
    @Transactional
    public void deleteAttachment(Long attachmentId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Attachment attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "附件不存在");
        }

        Document doc = getDocOrThrow(attachment.getDocId());
        TeamMember member = checkKbAccess(doc.getKbId(), currentUserId);

        // Uploader can delete their own attachments; otherwise require edit permission
        if (!attachment.getCreatedBy().equals(currentUserId)) {
            requireDocEdit(doc, member, currentUserId);
        }

        minioService.deleteFile(attachment.getMinioKey());
        attachmentMapper.deleteById(attachmentId);
    }

    private void requireDocEdit(Document doc, TeamMember member, Long userId) {
        if (doc.getCreatedBy().equals(userId)) {
            return;
        }
        if (member != null && member.isAdmin()) {
            return;
        }
        DocPermission permission = docPermissionMapper.selectOne(
                new LambdaQueryWrapper<DocPermission>()
                        .eq(DocPermission::getDocId, doc.getId())
                        .eq(DocPermission::getUserId, userId)
        );
        // Default: team members are read-only unless explicitly granted edit/manage.
        if (permission == null || !permission.canEdit()) {
            throw new BusinessException(ResultCode.DOC_PERMISSION_DENIED);
        }
    }

    private void requireDocManage(Document doc, TeamMember member, Long userId) {
        if (doc.getCreatedBy().equals(userId)) {
            return;
        }
        if (member != null && member.isAdmin()) {
            return;
        }
        DocPermission permission = docPermissionMapper.selectOne(
                new LambdaQueryWrapper<DocPermission>()
                        .eq(DocPermission::getDocId, doc.getId())
                        .eq(DocPermission::getUserId, userId)
        );
        if (permission == null || !permission.canManage()) {
            throw new BusinessException(ResultCode.DOC_PERMISSION_DENIED);
        }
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

    private Document getDocOrThrow(Long docId) {
        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        return doc;
    }

    private Document getAnyDocOrThrow(Long docId) {
        Document doc = documentMapper.selectById(docId);
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        return doc;
    }

    private DocumentVO convertToVO(Document doc) {
        DocumentVO vo = new DocumentVO();
        vo.setId(doc.getId());
        vo.setKbId(doc.getKbId());
        vo.setTitle(doc.getTitle());
        vo.setStatus(doc.getStatus());
        vo.setVersion(doc.getVersion());
        vo.setCollabMode(doc.getCollabMode());
        vo.setWordCount(doc.getWordCount());
        vo.setUpdatedAt(doc.getUpdatedAt());
        vo.setDeleted(doc.getDeleted());
        vo.setCreatedBy(doc.getCreatedBy());
        vo.setCreatedAt(doc.getCreatedAt());
        vo.setDraftUpdatedAt(doc.getDraftUpdatedAt());
        vo.setDraftUpdatedBy(doc.getDraftUpdatedBy());
        vo.setPublishedAt(doc.getPublishedAt());
        vo.setPublishedBy(doc.getPublishedBy());

        // Get KB name
        KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
        if (kb != null) {
            vo.setKbName(kb.getName());
        }

        // Get user names
        if (doc.getCreatedBy() != null) {
            SysUser creator = userMapper.selectById(doc.getCreatedBy());
            if (creator != null) {
                vo.setCreatorName(creator.getNickname() != null ? creator.getNickname() : creator.getUsername());
            }
        }

        if (doc.getDraftUpdatedBy() != null) {
            SysUser updater = userMapper.selectById(doc.getDraftUpdatedBy());
            if (updater != null) {
                vo.setDraftUpdaterName(updater.getNickname() != null ? updater.getNickname() : updater.getUsername());
            }
        }

        if (doc.getPublishedBy() != null) {
            SysUser publisher = userMapper.selectById(doc.getPublishedBy());
            if (publisher != null) {
                vo.setPublisherName(publisher.getNickname() != null ? publisher.getNickname() : publisher.getUsername());
            }
        }

        return vo;
    }

    private AttachmentVO convertToAttachmentVO(Attachment attachment) {
        AttachmentVO vo = new AttachmentVO();
        vo.setId(attachment.getId());
        vo.setDocId(attachment.getDocId());
        vo.setFilename(attachment.getFilename());
        vo.setFileSize(attachment.getFileSize());
        vo.setMimeType(attachment.getMimeType());
        vo.setCreatedAt(attachment.getCreatedAt());
        vo.setUrl(minioService.getFileUrl(attachment.getMinioKey()));
        return vo;
    }
}
