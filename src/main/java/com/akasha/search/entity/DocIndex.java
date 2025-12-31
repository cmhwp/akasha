package com.akasha.search.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocIndex {

    public static final String INDEX_NAME = "akasha_docs";

    private Long id;
    private Long kbId;
    private String kbName;
    private Long teamId;
    private String teamName;
    private String title;
    private String content;
    private Integer status;
    private Long createdBy;
    private String creatorName;
    private LocalDateTime createdAt;
    private LocalDateTime publishedAt;
    private Integer wordCount;
}
