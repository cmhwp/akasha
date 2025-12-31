package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("attachment")
public class Attachment implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long docId;

    private String filename;

    private String minioKey;

    private Long fileSize;

    private String mimeType;

    private Long createdBy;

    private LocalDateTime createdAt;
}
