package com.akasha.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchDTO {

    private String keyword;
    private Long kbId;
    private Long teamId;
    private Integer status;  // null = all, 0 = draft, 1 = published
    private Integer page;
    private Integer size;

    public int getPageOrDefault() {
        return page == null || page < 1 ? 1 : page;
    }

    public int getSizeOrDefault() {
        return size == null || size < 1 ? 20 : Math.min(size, 100);
    }

    public int getFrom() {
        return (getPageOrDefault() - 1) * getSizeOrDefault();
    }
}
