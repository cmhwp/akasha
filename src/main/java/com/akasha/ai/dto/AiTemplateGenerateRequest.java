package com.akasha.ai.dto;

import lombok.Data;

@Data
public class AiTemplateGenerateRequest {
    /**
     * One sentence requirement, e.g. "周报模板，包含本周目标/进展/风险/下周计划".
     */
    private String idea;
    /**
     * Optional: existing category names (for better suggestions).
     */
    private java.util.List<String> categories;
}

