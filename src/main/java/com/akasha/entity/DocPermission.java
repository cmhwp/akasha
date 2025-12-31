package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("doc_permission")
public class DocPermission implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long docId;

    private Long userId;

    private Integer permission;

    private Long invitedBy;

    private LocalDateTime createdAt;

    public static final int PERMISSION_READ = 1;
    public static final int PERMISSION_EDIT = 2;
    public static final int PERMISSION_MANAGE = 3;

    public boolean canRead() {
        return permission != null && permission >= PERMISSION_READ;
    }

    public boolean canEdit() {
        return permission != null && permission >= PERMISSION_EDIT;
    }

    public boolean canManage() {
        return permission != null && permission >= PERMISSION_MANAGE;
    }
}
