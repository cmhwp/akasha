package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CommentVO {

    private Long id;
    private Long docId;
    private Long parentId;
    private String content;
    private String quoteText;
    private Long createdBy;
    private String creatorName;
    private String creatorAvatar;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 回复的目标用户（用于@提及显示）
    private Long replyToId;
    private String replyToName;

    private List<CommentVO> replies;
}
