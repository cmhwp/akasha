package com.akasha.vo;

import lombok.Data;

@Data
public class SearchStatusVO {
    private boolean esReachable;
    private boolean indexExists;
    private long docCount;
    private String indexName;
}

