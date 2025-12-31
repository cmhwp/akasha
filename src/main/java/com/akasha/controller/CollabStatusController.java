package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.websocket.dto.OnlineUser;
import com.akasha.websocket.service.CollabSessionManager;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/docs/{docId}/collab")
@RequiredArgsConstructor
public class CollabStatusController {

    private final CollabSessionManager sessionManager;
    private final DocumentMapper documentMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMemberMapper teamMemberMapper;

    /**
     * Get online users for a document
     */
    @GetMapping("/online")
    public Result<List<OnlineUser>> getOnlineUsers(@PathVariable Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        checkDocAccess(docId, currentUserId);
        List<OnlineUser> onlineUsers = sessionManager.getOnlineUsers(docId);
        return Result.success(onlineUsers);
    }

    /**
     * Get collaboration status
     */
    @GetMapping("/status")
    public Result<Map<String, Object>> getCollabStatus(@PathVariable Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        checkDocAccess(docId, currentUserId);
        Map<String, Object> status = new HashMap<>();
        int onlineCount = sessionManager.getOnlineUserCount(docId);
        boolean useWebSocket = sessionManager.shouldUseWebSocket(docId);

        status.put("onlineCount", onlineCount);
        status.put("useWebSocket", useWebSocket);
        status.put("collabMode", useWebSocket ? "websocket" : "http");

        return Result.success(status);
    }

    private void checkDocAccess(Long docId, Long userId) {
        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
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
    }
}
