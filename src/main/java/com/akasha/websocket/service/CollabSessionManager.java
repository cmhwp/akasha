package com.akasha.websocket.service;

import com.akasha.websocket.dto.CollabMessage;
import com.akasha.websocket.dto.OnlineUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class CollabSessionManager {

    // Document ID -> Session ID -> OnlineUser
    private final Map<Long, Map<String, OnlineUser>> docSessions = new ConcurrentHashMap<>();

    // Session ID -> Document ID (for quick lookup during disconnect)
    private final Map<String, Long> sessionDocMap = new ConcurrentHashMap<>();

    // Predefined colors for users
    private static final String[] USER_COLORS = {
            "#FF6B6B", "#4ECDC4", "#45B7D1", "#96CEB4",
            "#FFEAA7", "#DDA0DD", "#98D8C8", "#F7DC6F",
            "#BB8FCE", "#85C1E9", "#F8B500", "#00CED1"
    };

    /**
     * User joins document collaboration
     */
    public OnlineUser joinDocument(Long docId, Long userId, String username,
                                    String nickname, String avatar, String sessionId) {
        OnlineUser user = OnlineUser.builder()
                .userId(userId)
                .username(username)
                .nickname(nickname)
                .avatar(avatar)
                .sessionId(sessionId)
                .joinedAt(LocalDateTime.now())
                .color(assignColor(docId))
                .build();

        docSessions.computeIfAbsent(docId, k -> new ConcurrentHashMap<>())
                .put(sessionId, user);
        sessionDocMap.put(sessionId, docId);

        log.info("User {} joined document {} collaboration, session: {}",
                username, docId, sessionId);

        return user;
    }

    /**
     * User leaves document collaboration
     */
    public OnlineUser leaveDocument(String sessionId) {
        Long docId = sessionDocMap.remove(sessionId);
        if (docId == null) {
            return null;
        }

        Map<String, OnlineUser> sessions = docSessions.get(docId);
        if (sessions != null) {
            OnlineUser user = sessions.remove(sessionId);

            // Clean up empty document sessions
            if (sessions.isEmpty()) {
                docSessions.remove(docId);
            }

            if (user != null) {
                log.info("User {} left document {} collaboration",
                        user.getUsername(), docId);
            }
            return user;
        }
        return null;
    }

    /**
     * Get all online users for a document
     */
    public List<OnlineUser> getOnlineUsers(Long docId) {
        Map<String, OnlineUser> sessions = docSessions.get(docId);
        if (sessions == null || sessions.isEmpty()) {
            return Collections.emptyList();
        }
        return new ArrayList<>(sessions.values());
    }

    /**
     * Get online user count for a document
     */
    public int getOnlineUserCount(Long docId) {
        Map<String, OnlineUser> sessions = docSessions.get(docId);
        return sessions == null ? 0 : sessions.size();
    }

    /**
     * Check if document should use WebSocket mode (multiple users online)
     */
    public boolean shouldUseWebSocket(Long docId) {
        return getOnlineUserCount(docId) > 1;
    }

    /**
     * Update user cursor position
     */
    public void updateCursor(String sessionId, CollabMessage.CursorPosition cursor) {
        Long docId = sessionDocMap.get(sessionId);
        if (docId != null) {
            Map<String, OnlineUser> sessions = docSessions.get(docId);
            if (sessions != null) {
                OnlineUser user = sessions.get(sessionId);
                if (user != null) {
                    user.setCursor(cursor);
                }
            }
        }
    }

    /**
     * Update user selection range
     */
    public void updateSelection(String sessionId, CollabMessage.SelectionRange selection) {
        Long docId = sessionDocMap.get(sessionId);
        if (docId != null) {
            Map<String, OnlineUser> sessions = docSessions.get(docId);
            if (sessions != null) {
                OnlineUser user = sessions.get(sessionId);
                if (user != null) {
                    user.setSelection(selection);
                }
            }
        }
    }

    /**
     * Get user by session ID
     */
    public OnlineUser getUserBySession(String sessionId) {
        Long docId = sessionDocMap.get(sessionId);
        if (docId != null) {
            Map<String, OnlineUser> sessions = docSessions.get(docId);
            if (sessions != null) {
                return sessions.get(sessionId);
            }
        }
        return null;
    }

    /**
     * Get document ID by session
     */
    public Long getDocIdBySession(String sessionId) {
        return sessionDocMap.get(sessionId);
    }

    /**
     * Assign a color to the user
     */
    private String assignColor(Long docId) {
        Map<String, OnlineUser> sessions = docSessions.get(docId);
        int index = sessions == null ? 0 : sessions.size();
        return USER_COLORS[index % USER_COLORS.length];
    }

    /**
     * Get all active document IDs
     */
    public Set<Long> getActiveDocuments() {
        return new HashSet<>(docSessions.keySet());
    }
}
