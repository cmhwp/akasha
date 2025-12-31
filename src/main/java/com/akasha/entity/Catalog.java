package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("catalog")
public class Catalog extends BaseEntity {

    private Long kbId;

    private Long parentId;

    private String name;

    private Integer type;

    private Long docId;

    private Integer sortOrder;

    public static final int TYPE_DIRECTORY = 0;
    public static final int TYPE_DOCUMENT = 1;

    public boolean isDirectory() {
        return type != null && type == TYPE_DIRECTORY;
    }

    public boolean isDocument() {
        return type != null && type == TYPE_DOCUMENT;
    }
}
