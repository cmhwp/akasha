package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TemplateVO {

    private Long id;
    private String name;
    private String description;
    private String category;
    private String coverUrl;
    private Boolean isSystem;
    /**
     * 0-draft 1-pending 2-approved 3-rejected
     */
    private Integer status;
    private Long approvedBy;
    private LocalDateTime approvedAt;
    private String rejectReason;
    private Long createdBy;
    private String creatorName;
    private LocalDateTime createdAt;
}
