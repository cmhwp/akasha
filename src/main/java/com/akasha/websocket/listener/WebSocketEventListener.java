package com.akasha.websocket.listener;

import com.akasha.websocket.dto.CollabMessage;
import com.akasha.websocket.dto.OnlineUser;
import com.akasha.websocket.service.CollabSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketEventListener {

    private final CollabSessionManager sessionManager;
    private final SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        log.info("WebSocket session connected: {}", sessionId);
    }

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();

        // Get document ID before removing user
        Long docId = sessionManager.getDocIdBySession(sessionId);

        // Remove user from collaboration session
        OnlineUser user = sessionManager.leaveDocument(sessionId);

        if (user != null && docId != null) {
            // Notify other users about the leave
            CollabMessage leaveMessage = CollabMessage.builder()
                    .type(CollabMessage.TYPE_LEAVE)
                    .docId(docId)
                    .userId(user.getUserId())
                    .username(user.getNickname() != null ? user.getNickname() : user.getUsername())
                    .avatar(user.getAvatar())
                    .timestamp(LocalDateTime.now())
                    .build();

            messagingTemplate.convertAndSend("/topic/doc/" + docId, leaveMessage);

            log.info("User {} disconnected from document {}", user.getUsername(), docId);
        }
    }
}
