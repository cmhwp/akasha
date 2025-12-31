package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.Document;
import com.akasha.entity.DocPermission;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.DocPermissionMapper;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.websocket.service.CollabPresenceManager;
import com.akasha.websocket.vo.CollabHandshakeVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CollabHandshakeController {

    private final CollabPresenceManager presenceManager;
    private final DocumentMapper documentMapper;
    private final DocPermissionMapper docPermissionMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMemberMapper teamMemberMapper;

    @PostMapping("/api/docs/{docId}/collab/handshake")
    public Result<CollabHandshakeVO> handshake(@PathVariable Long docId, HttpServletRequest request) {
        return Result.success(doHandshake(docId, request));
    }

    @PostMapping("/api/v1/docs/{docId}/collab/handshake")
    public Result<CollabHandshakeVO> handshakeV1(@PathVariable Long docId, HttpServletRequest request) {
        return Result.success(doHandshake(docId, request));
    }

    private CollabHandshakeVO doHandshake(Long docId, HttpServletRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        checkDocAccess(docId, userId);
        int activeEditors = presenceManager.touch(docId, userId);

        CollabHandshakeVO vo = new CollabHandshakeVO();
        if (activeEditors <= 1) {
            vo.setMode("HTTP_SOLO");
            return vo;
        }

        vo.setMode("WS_COLLAB");
        vo.setWsUrl(buildWsUrl(request));
        return vo;
    }

    private String buildWsUrl(HttpServletRequest request) {
        String scheme = request.isSecure() ? "wss" : "ws";
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean defaultPort = (scheme.equals("ws") && port == 80) || (scheme.equals("wss") && port == 443);
        String base = defaultPort ? scheme + "://" + host : scheme + "://" + host + ":" + port;
        return base + "/ws";
    }

    private void checkDocAccess(Long docId, Long userId) {
        Document doc = documentMapper.selectById(docId);
        if (doc == null || doc.getDeleted() != null && doc.getDeleted() == 1) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
        if (kb == null || kb.getDeleted() != null && kb.getDeleted() == 1) {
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

        // Enforce KB visibility
        if (kb.isPrivate() && (kb.getCreatedBy() == null || !kb.getCreatedBy().equals(userId)) && !member.isAdmin()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        // Handshake is for on-demand collaboration; require edit permission
        if (doc.getCreatedBy() != null && doc.getCreatedBy().equals(userId)) {
            return;
        }
        if (member.isAdmin()) {
            return;
        }
        DocPermission permission = docPermissionMapper.selectOne(
                new LambdaQueryWrapper<DocPermission>()
                        .eq(DocPermission::getDocId, docId)
                        .eq(DocPermission::getUserId, userId)
        );
        if (permission == null || !permission.canEdit()) {
            throw new BusinessException(ResultCode.DOC_PERMISSION_DENIED);
        }
    }
}
