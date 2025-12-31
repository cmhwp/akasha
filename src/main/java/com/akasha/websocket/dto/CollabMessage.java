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
public class CollabMessage {

    /**
     * Message types
     */
    public static final String TYPE_JOIN = "JOIN";
    public static final String TYPE_LEAVE = "LEAVE";
    public static final String TYPE_OP = "OP";
    public static final String TYPE_CURSOR = "CURSOR";
    public static final String TYPE_SELECTION = "SELECTION";
    public static final String TYPE_SYNC = "SYNC";

    private String type;
    private Long docId;
    private Long userId;
    private String username;
    private String avatar;
    /**
     * Full document content (SYNC only)
     */
    private String content;
    /**
     * Server revision after applying this message (SYNC/OP)
     */
    private Integer revision;
    /**
     * Client base revision for OP
     */
    private Integer baseRevision;
    /**
     * Client id for de-dup/echo/ack
     */
    private String clientId;
    /**
     * Client sequence number for matching outstanding op
     */
    private Long seq;
    /**
     * Text OT components for OP
     */
    private java.util.List<TextOpComponent> ops;
    private CursorPosition cursor;
    private SelectionRange selection;
    private LocalDateTime timestamp;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CursorPosition {
        private Integer line;
        private Integer column;
        /**
         * Linear caret offset within the editor text (0-based).
         * Used by frontend to render cursor without relying on a textarea.
         */
        private Integer offset;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SelectionRange {
        private Integer startLine;
        private Integer startColumn;
        private Integer endLine;
        private Integer endColumn;
        /**
         * Linear selection offsets within the editor text (0-based).
         */
        private Integer startOffset;
        private Integer endOffset;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TextOpComponent {
        /**
         * retain / insert / delete
         */
        private String type;
        /**
         * For retain/delete: count
         */
        private Integer count;
        /**
         * For insert: text
         */
        private String text;
    }
}
