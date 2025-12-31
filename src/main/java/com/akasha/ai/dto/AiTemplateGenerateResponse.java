package com.akasha.ai.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiTemplateGenerateResponse {
    private String name;
    private String description;
    private String category;
    private List<String> tags;
    private String coverCopy;
    private String markdown;
}

