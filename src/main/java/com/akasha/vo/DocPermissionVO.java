package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocPermissionVO {

    private Long id;
    private Long docId;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private Integer permission;
    private Long invitedBy;
    private String inviterName;
    private LocalDateTime createdAt;
}
