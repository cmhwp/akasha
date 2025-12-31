package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RecentDocVO {

    private Long docId;
    private Long kbId;
    private String kbName;

    private String title;
    private LocalDateTime updatedAt;
    private LocalDateTime draftUpdatedAt;
}

