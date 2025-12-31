package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("doc_template")
public class DocTemplate extends BaseEntity {

    /**
     * 0-draft 1-pending 2-approved 3-rejected
     */
    private Integer status;

    private Long approvedBy;

    private java.time.LocalDateTime approvedAt;

    private String rejectReason;

    private String name;

    private String description;

    private String contentKey;

    private String category;

    private String coverUrl;

    private Integer isSystem;

    private Long createdBy;

    public boolean isSystemTemplate() {
        return isSystem != null && isSystem == 1;
    }

    public boolean isApproved() {
        return status != null && status == 2;
    }
}
