package com.akasha.websocket.vo;

import lombok.Data;

@Data
public class CollabHandshakeVO {

    /**
     * HTTP_SOLO | WS_COLLAB
     */
    private String mode;

    /**
     * When mode == WS_COLLAB
     */
    private String wsUrl;
}

