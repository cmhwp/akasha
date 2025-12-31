package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CatalogVO {

    private Long id;
    private Long kbId;
    private Long parentId;
    private String name;
    private Integer type;
    private Long docId;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<CatalogVO> children;
}
