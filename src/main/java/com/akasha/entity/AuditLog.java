package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("audit_log")
public class AuditLog implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long teamId;
    private Long kbId;
    private Long docId;

    private Long actorUserId;
    private Long targetUserId;

    private String action;
    private String detail;

    private LocalDateTime createdAt;
}

