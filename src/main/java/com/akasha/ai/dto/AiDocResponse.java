package com.akasha.ai.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiDocResponse {
    private String output;
    private List<Citation> citations;

    @Data
    public static class Citation {
        private String quote;
        private Integer start;
        private Integer end;
    }
}

