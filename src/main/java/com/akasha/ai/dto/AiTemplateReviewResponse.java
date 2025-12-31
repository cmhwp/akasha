package com.akasha.ai.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiTemplateReviewResponse {
    private Integer score;
    private List<String> issues;
    private List<String> placeholderSuggestions;
    private String suggestedCategory;
    private List<String> suggestedTags;
    private String coverCopy;
}

