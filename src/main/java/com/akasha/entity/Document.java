package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("document")
public class Document extends BaseEntity {

    private Long kbId;

    private String title;

    private String draftContentKey;

    private LocalDateTime draftUpdatedAt;

    private Long draftUpdatedBy;

    private String publishedContentKey;

    private LocalDateTime publishedAt;

    private Long publishedBy;

    @Version
    @TableField("version")
    private Integer version;

    private Integer collabMode;

    private Integer status;

    private Integer wordCount;

    private Long createdBy;

    public static final int STATUS_DRAFT = 0;
    public static final int STATUS_PUBLISHED = 1;
    public static final int STATUS_ARCHIVED = 2;

    public static final int COLLAB_HTTP = 0;
    public static final int COLLAB_WEBSOCKET = 1;

    public boolean isDraft() {
        return status == null || status == STATUS_DRAFT;
    }

    public boolean isPublished() {
        return status != null && status == STATUS_PUBLISHED;
    }
}
