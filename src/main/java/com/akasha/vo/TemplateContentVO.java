package com.akasha.vo;

import lombok.Data;

@Data
public class TemplateContentVO {

    private Long id;
    private String name;
    private String description;
    private String category;
    private String coverUrl;
    /**
     * 0-draft 1-pending 2-approved 3-rejected
     */
    private Integer status;
    private String content;
}
