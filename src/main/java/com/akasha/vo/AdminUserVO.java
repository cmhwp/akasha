package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminUserVO {

    private Long id;
    private String username;
    private String nickname;
    private String email;
    private String avatar;
    private boolean admin;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

