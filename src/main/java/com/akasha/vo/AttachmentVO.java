package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AttachmentVO {

    private Long id;
    private Long docId;
    private String filename;
    private Long fileSize;
    private String mimeType;
    private String url;
    private LocalDateTime createdAt;
}
