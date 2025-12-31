package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TeamVO {

    private Long id;
    private String name;
    private String description;
    private Long ownerId;
    private String ownerName;
    private String avatar;
    private Integer memberCount;
    private String myRole;
    private LocalDateTime createdAt;
}
