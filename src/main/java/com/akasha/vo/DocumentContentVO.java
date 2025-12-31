package com.akasha.vo;

import lombok.Data;

@Data
public class DocumentContentVO {

    private Long id;
    private String title;
    private String content;
    private Integer version;
    private Integer status;
    private Integer collabMode;
}
