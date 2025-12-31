package com.akasha.ai.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiKbQaResponse {
    private String answer;
    private List<Citation> citations;

    @Data
    public static class Citation {
        private Long docId;
        private String title;
        private String quote;
    }
}

