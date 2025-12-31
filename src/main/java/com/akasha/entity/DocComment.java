package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("doc_comment")
public class DocComment extends BaseEntity {

    private Long docId;

    private Long parentId;

    private String content;

    private String quoteText;

    private Long createdBy;
}
