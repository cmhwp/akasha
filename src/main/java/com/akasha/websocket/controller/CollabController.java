package com.akasha.websocket.controller;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.entity.DocPermission;
import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.SysUser;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.DocPermissionMapper;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.security.UserPrincipal;
import com.akasha.websocket.dto.CollabMessage;
import com.akasha.websocket.dto.OnlineUser;
import com.akasha.websocket.service.CollabDraftSaveService;
import com.akasha.websocket.service.CollabOtService;
import com.akasha.websocket.service.CollabSessionManager;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Controller
@RequiredArgsConstructor
public class CollabController {

    private final CollabSessionManager sessionManager;
    private final SimpMessagingTemplate messagingTemplate;
    private final DocumentMapper documentMapper;
    private final DocPermissionMapper docPermissionMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final SysUserMapper userMapper;
    private final CollabDraftSaveService draftSaveService;
    private final CollabOtService otService;

    /**
     * User joins document collaboration
     */
    @MessageMapping("/doc/{docId}/join")
    public void joinDocument(@DestinationVariable Long docId,
                             SimpMessageHeaderAccessor headerAccessor,
                             Principal principal) {
        String sessionId = headerAccessor.getSessionId();
        UserPrincipal userPrincipal = (UserPrincipal) ((org.springframework.security.authentication.UsernamePasswordAuthenticationToken) principal).getPrincipal();

        Long userId = userPrincipal.getId();
        String username = userPrincipal.getUsername();

        // Get user details
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // Verify document exists
        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }

        requireDocEditAccess(doc, userId);
        log.debug("WS join: docId={}, userId={}, sessionId={}", docId, userId, sessionId);

        // Join session
        sessionManager.joinDocument(
                docId, userId, username,
                user.getNickname(), user.getAvatar(), sessionId
        );

        // Get all online users
        List<OnlineUser> onlineUsers = sessionManager.getOnlineUsers(docId);

        // Notify all users about new member
        CollabMessage joinMessage = CollabMessage.builder()
                .type(CollabMessage.TYPE_JOIN)
                .docId(docId)
                .userId(userId)
                .username(user.getNickname() != null ? user.getNickname() : username)
                .avatar(user.getAvatar())
                .timestamp(LocalDateTime.now())
                .build();

        messagingTemplate.convertAndSend("/topic/doc/" + docId, joinMessage);

        // Send current document state to the new user (authoritative in-memory state)
        CollabOtService.DocState state = otService.getOrInit(docId);

        CollabMessage syncMessage = CollabMessage.builder()
                .type(CollabMessage.TYPE_SYNC)
                .docId(docId)
                .content(state.content != null ? state.content : "")
                .revision(state.revision)
                .timestamp(LocalDateTime.now())
                .build();

        messagingTemplate.convertAndSendToUser(
                sessionId, "/queue/doc/" + docId + "/sync", syncMessage,
                createHeaders(sessionId)
        );

        log.info("User {} joined document {} collaboration, online users: {}",
                username, docId, onlineUsers.size());
    }

    /**
     * Operational Transform v2: client sends ops with baseRevision, server transforms/applies and broadcasts.
     */
    @MessageMapping("/doc/{docId}/op")
    public void handleOp(@DestinationVariable Long docId,
                         @Payload CollabMessage message,
                         SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        OnlineUser user = sessionManager.getUserBySession(sessionId);
        if (user == null) {
            return;
        }

        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        requireDocEditAccess(doc, user.getUserId());

        Integer baseRevision = message.getBaseRevision();
        String clientId = message.getClientId();
        Long seq = message.getSeq();
        if (baseRevision == null || baseRevision <= 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "baseRevision不能为空");
        }
        if (clientId == null || clientId.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "clientId不能为空");
        }
        if (seq == null || seq <= 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "seq不能为空");
        }

        CollabOtService.ApplyResult result = otService.applyOp(docId, baseRevision, message.getOps(), clientId);
        if (result instanceof CollabOtService.ApplyResult.NeedSync s) {
            CollabMessage sync = CollabMessage.builder()
                    .type(CollabMessage.TYPE_SYNC)
                    .docId(docId)
                    .content(s.content())
                    .revision(s.revision())
                    .timestamp(LocalDateTime.now())
                    .build();
            messagingTemplate.convertAndSendToUser(
                    sessionId, "/queue/doc/" + docId + "/sync", sync,
                    createHeaders(sessionId)
            );
            return;
        }
        CollabOtService.ApplyResult.Applied applied = (CollabOtService.ApplyResult.Applied) result;

        CollabMessage opBroadcast = CollabMessage.builder()
                .type(CollabMessage.TYPE_OP)
                .docId(docId)
                .userId(user.getUserId())
                .username(user.getNickname() != null ? user.getNickname() : user.getUsername())
                .clientId(clientId)
                .seq(seq)
                .baseRevision(baseRevision)
                .revision(applied.revision())
                .ops(applied.ops())
                .timestamp(LocalDateTime.now())
                .build();

        List<OnlineUser> onlineUsers = sessionManager.getOnlineUsers(docId);
        for (OnlineUser onlineUser : onlineUsers) {
            if (onlineUser.getSessionId() == null) continue;
            messagingTemplate.convertAndSendToUser(
                    onlineUser.getSessionId(),
                    "/queue/doc/" + docId + "/op",
                    opBroadcast,
                    createHeaders(onlineUser.getSessionId())
            );
        }

        // Persist draft (debounced) with authoritative revision.
        draftSaveService.submit(docId, user.getUserId(), applied.content(), applied.revision());
    }

    /**
     * Request latest snapshot without broadcasting JOIN (used when version mismatch happens client-side).
     */
    @MessageMapping("/doc/{docId}/sync-request")
    public void requestSync(@DestinationVariable Long docId,
                            SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        OnlineUser user = sessionManager.getUserBySession(sessionId);
        if (user == null) {
            return;
        }

        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        requireDocEditAccess(doc, user.getUserId());

        CollabOtService.DocState state = otService.getOrInit(docId);
        CollabMessage sync = CollabMessage.builder()
                .type(CollabMessage.TYPE_SYNC)
                .docId(docId)
                .content(state.content != null ? state.content : "")
                .revision(state.revision)
                .timestamp(LocalDateTime.now())
                .build();
        messagingTemplate.convertAndSendToUser(
                sessionId, "/queue/doc/" + docId + "/sync", sync,
                createHeaders(sessionId)
        );
    }

    /**
     * Broadcast cursor position
     */
    @MessageMapping("/doc/{docId}/cursor")
    public void handleCursorMove(@DestinationVariable Long docId,
                                 @Payload CollabMessage message,
                                 SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        OnlineUser user = sessionManager.getUserBySession(sessionId);

        if (user == null) {
            return;
        }

        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        requireDocEditAccess(doc, user.getUserId());
        log.debug("WS cursor: docId={}, userId={}, sessionId={}, cursor={}",
                docId, user.getUserId(), sessionId, message != null ? message.getCursor() : null);

        // Update cursor in session
        sessionManager.updateCursor(sessionId, message.getCursor());

        // Build broadcast message
        CollabMessage cursorMessage = CollabMessage.builder()
                .type(CollabMessage.TYPE_CURSOR)
                .docId(docId)
                .userId(user.getUserId())
                .username(user.getNickname() != null ? user.getNickname() : user.getUsername())
                .cursor(message.getCursor())
                .timestamp(LocalDateTime.now())
                .build();

        // Broadcast to all other users
        messagingTemplate.convertAndSend("/topic/doc/" + docId + "/cursor", cursorMessage);
    }

    /**
     * Broadcast selection range
     */
    @MessageMapping("/doc/{docId}/selection")
    public void handleSelection(@DestinationVariable Long docId,
                                @Payload CollabMessage message,
                                SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        OnlineUser user = sessionManager.getUserBySession(sessionId);

        if (user == null) {
            return;
        }

        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        requireDocEditAccess(doc, user.getUserId());
        log.debug("WS selection: docId={}, userId={}, sessionId={}, selection={}",
                docId, user.getUserId(), sessionId, message != null ? message.getSelection() : null);

        // Update selection in session
        sessionManager.updateSelection(sessionId, message.getSelection());

        // Build broadcast message
        CollabMessage selectionMessage = CollabMessage.builder()
                .type(CollabMessage.TYPE_SELECTION)
                .docId(docId)
                .userId(user.getUserId())
                .username(user.getNickname() != null ? user.getNickname() : user.getUsername())
                .selection(message.getSelection())
                .timestamp(LocalDateTime.now())
                .build();

        // Broadcast to all other users
        messagingTemplate.convertAndSend("/topic/doc/" + docId + "/selection", selectionMessage);
    }

    /**
     * User leaves document
     */
    @MessageMapping("/doc/{docId}/leave")
    public void leaveDocument(@DestinationVariable Long docId,
                              SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        OnlineUser user = sessionManager.leaveDocument(sessionId);

        if (user != null) {
            CollabMessage leaveMessage = CollabMessage.builder()
                    .type(CollabMessage.TYPE_LEAVE)
                    .docId(docId)
                    .userId(user.getUserId())
                    .username(user.getNickname() != null ? user.getNickname() : user.getUsername())
                    .timestamp(LocalDateTime.now())
                    .build();

            messagingTemplate.convertAndSend("/topic/doc/" + docId, leaveMessage);
        }
    }

    private java.util.Map<String, Object> createHeaders(String sessionId) {
        java.util.Map<String, Object> headers = new java.util.HashMap<>();
        headers.put("simpSessionId", sessionId);
        return headers;
    }

    private void requireDocEditAccess(Document doc, Long userId) {
        if (doc.getCreatedBy() != null && doc.getCreatedBy().equals(userId)) {
            return;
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

        if (member.isAdmin()) {
            return;
        }

        DocPermission permission = docPermissionMapper.selectOne(
                new LambdaQueryWrapper<DocPermission>()
                        .eq(DocPermission::getDocId, doc.getId())
                        .eq(DocPermission::getUserId, userId)
        );
        if (permission == null || !permission.canEdit()) {
            throw new BusinessException(ResultCode.DOC_PERMISSION_DENIED);
        }
    }
}
