package com.akasha.vo;

import lombok.Data;

import java.util.List;

@Data
public class PageVO<T> {

    private long page;
    private long size;
    private long total;
    private List<T> records;
}

