package com.akasha.ai.dto;

import lombok.Data;

@Data
public class AiSearchRequest {
    private String q;
    private Long kbId;
    private Long teamId;
    private Integer status;
    private Integer size;
}

