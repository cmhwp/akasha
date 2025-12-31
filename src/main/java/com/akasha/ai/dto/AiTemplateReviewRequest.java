package com.akasha.ai.dto;

import lombok.Data;

@Data
public class AiTemplateReviewRequest {
    private String markdown;
    private java.util.List<String> categories;
}

