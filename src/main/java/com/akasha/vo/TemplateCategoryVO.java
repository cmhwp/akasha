package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TemplateCategoryVO {
    private Long id;
    private String name;
    private String description;
    private Integer sortOrder;
    private Long createdBy;
    private LocalDateTime createdAt;
}

