package com.akasha.websocket.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OnlineUser {

    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private String sessionId;
    private LocalDateTime joinedAt;
    private CollabMessage.CursorPosition cursor;
    private CollabMessage.SelectionRange selection;
    private String color;  // User color for cursor/selection highlighting
}
