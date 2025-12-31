package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("template_category")
public class TemplateCategory extends BaseEntity {

    private String name;

    private String description;

    private Integer sortOrder;

    private Long createdBy;
}

