package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocumentVO {

    private Long id;
    private Long kbId;
    private String kbName;
    private String title;
    private Integer status;
    private Integer version;
    private Integer collabMode;
    private Integer wordCount;
    private LocalDateTime updatedAt;
    private Integer deleted;

    private Long createdBy;
    private String creatorName;
    private LocalDateTime createdAt;

    private LocalDateTime draftUpdatedAt;
    private Long draftUpdatedBy;
    private String draftUpdaterName;

    private LocalDateTime publishedAt;
    private Long publishedBy;
    private String publisherName;
}
