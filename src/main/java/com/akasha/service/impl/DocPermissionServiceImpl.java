package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.audit.AuditAction;
import com.akasha.dto.AddDocPermissionDTO;
import com.akasha.entity.*;
import com.akasha.mapper.*;
import com.akasha.service.DocPermissionService;
import com.akasha.service.AuditLogService;
import com.akasha.vo.DocPermissionVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DocPermissionServiceImpl implements DocPermissionService {

    private final DocPermissionMapper permissionMapper;
    private final DocumentMapper documentMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final SysUserMapper userMapper;
    private final AuditLogService auditLogService;

    @Override
    public List<DocPermissionVO> getDocPermissions(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        checkDocAccess(docId, currentUserId, false);

        List<DocPermission> permissions = permissionMapper.selectList(
                new LambdaQueryWrapper<DocPermission>()
                        .eq(DocPermission::getDocId, docId)
        );

        List<Long> userIds = permissions.stream()
                // List.of() does not accept nulls; invitedBy could be null for legacy rows.
                .flatMap(p -> Stream.of(p.getUserId(), p.getInvitedBy()))
                .filter(id -> id != null && id > 0)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() :
                userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, u -> u));

        return permissions.stream()
                .map(p -> convertToVO(p, userMap))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DocPermissionVO addPermission(Long docId, AddDocPermissionDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        checkDocAccess(docId, currentUserId, true);

        Document doc = documentMapper.selectById(docId);
        KnowledgeBase kb = doc == null ? null : kbMapper.selectById(doc.getKbId());
        if (doc == null || kb == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }

        // Check if user exists
        SysUser user = userMapper.selectById(dto.getUserId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // Check if already has permission
        Long count = permissionMapper.selectCount(
                new LambdaQueryWrapper<DocPermission>()
                        .eq(DocPermission::getDocId, docId)
                        .eq(DocPermission::getUserId, dto.getUserId())
        );
        if (count > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "用户已有该文档权限");
        }

        DocPermission permission = new DocPermission();
        permission.setDocId(docId);
        permission.setUserId(dto.getUserId());
        permission.setPermission(dto.getPermission());
        permission.setInvitedBy(currentUserId);
        permission.setCreatedAt(LocalDateTime.now());
        permissionMapper.insert(permission);

        auditLogService.record(kb.getTeamId(), doc.getKbId(), docId, AuditAction.DOC_PERMISSION_ADD, dto.getUserId(),
                "permission=" + dto.getPermission());

        Map<Long, SysUser> userMap = Map.of(
                dto.getUserId(), user,
                currentUserId, userMapper.selectById(currentUserId)
        );

        return convertToVO(permission, userMap);
    }

    @Override
    @Transactional
    public DocPermissionVO updatePermission(Long permissionId, Integer permission) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        DocPermission docPermission = permissionMapper.selectById(permissionId);
        if (docPermission == null) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "权限记录不存在");
        }

        checkDocAccess(docPermission.getDocId(), currentUserId, true);

        Document doc = documentMapper.selectById(docPermission.getDocId());
        KnowledgeBase kb = doc == null ? null : kbMapper.selectById(doc.getKbId());
        if (doc == null || kb == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }

        Integer oldPermission = docPermission.getPermission();
        docPermission.setPermission(permission);
        permissionMapper.updateById(docPermission);

        auditLogService.record(kb.getTeamId(), doc.getKbId(), doc.getId(), AuditAction.DOC_PERMISSION_UPDATE, docPermission.getUserId(),
                "from=" + oldPermission + ",to=" + permission);

        List<Long> userIds = Stream.of(docPermission.getUserId(), docPermission.getInvitedBy())
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() :
                userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, u -> u));

        return convertToVO(docPermission, userMap);
    }

    @Override
    @Transactional
    public void removePermission(Long permissionId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        DocPermission docPermission = permissionMapper.selectById(permissionId);
        if (docPermission == null) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "权限记录不存在");
        }

        checkDocAccess(docPermission.getDocId(), currentUserId, true);

        permissionMapper.deleteById(permissionId);

        Document doc = documentMapper.selectById(docPermission.getDocId());
        KnowledgeBase kb = doc == null ? null : kbMapper.selectById(doc.getKbId());
        if (kb != null && doc != null) {
            auditLogService.record(kb.getTeamId(), doc.getKbId(), doc.getId(), AuditAction.DOC_PERMISSION_REMOVE, docPermission.getUserId(), null);
        }
    }

    private void checkDocAccess(Long docId, Long userId, boolean requireManage) {
        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }

        // Check if creator
        if (doc.getCreatedBy().equals(userId)) {
            return;
        }

        // Check team membership
        KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
        if (kb != null) {
            TeamMember member = teamMemberMapper.selectOne(
                    new LambdaQueryWrapper<TeamMember>()
                            .eq(TeamMember::getTeamId, kb.getTeamId())
                            .eq(TeamMember::getUserId, userId)
            );
            if (member != null && member.isAdmin()) {
                return;
            }
        }

        // Check doc permission
        DocPermission permission = permissionMapper.selectOne(
                new LambdaQueryWrapper<DocPermission>()
                        .eq(DocPermission::getDocId, docId)
                        .eq(DocPermission::getUserId, userId)
        );
        if (permission == null) {
            throw new BusinessException(ResultCode.DOC_PERMISSION_DENIED);
        }

        if (requireManage && !permission.canManage()) {
            throw new BusinessException(ResultCode.DOC_PERMISSION_DENIED);
        }
    }

    private DocPermissionVO convertToVO(DocPermission permission, Map<Long, SysUser> userMap) {
        DocPermissionVO vo = new DocPermissionVO();
        vo.setId(permission.getId());
        vo.setDocId(permission.getDocId());
        vo.setUserId(permission.getUserId());
        vo.setPermission(permission.getPermission());
        vo.setInvitedBy(permission.getInvitedBy());
        vo.setCreatedAt(permission.getCreatedAt());

        SysUser user = userMap.get(permission.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }

        SysUser inviter = userMap.get(permission.getInvitedBy());
        if (inviter != null) {
            vo.setInviterName(inviter.getNickname() != null ? inviter.getNickname() : inviter.getUsername());
        }

        return vo;
    }
}
