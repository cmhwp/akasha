package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeBaseVO {

    private Long id;
    private Long teamId;
    private String teamName;
    private String name;
    private String description;
    private Integer visibility;
    private Long createdBy;
    private String creatorName;
    private Integer docCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
