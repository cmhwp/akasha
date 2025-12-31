package com.akasha.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultVO {

    private Long total;
    private List<SearchHit> hits;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SearchHit {
        private Long id;
        private Long kbId;
        private String kbName;
        private Long teamId;
        private String teamName;
        private String title;
        private String highlight;  // Highlighted content snippet
        private Integer status;
        private String creatorName;
        private LocalDateTime createdAt;
        private LocalDateTime publishedAt;
        private Double score;
    }
}
