package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuditLogVO {

    private Long id;
    private Long teamId;
    private Long kbId;
    private Long docId;

    private String action;
    private String detail;

    private UserBasicVO actor;
    private UserBasicVO target;

    private LocalDateTime createdAt;
}

