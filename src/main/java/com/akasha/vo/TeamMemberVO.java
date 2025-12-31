package com.akasha.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TeamMemberVO {

    private Long id;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private String role;
    private LocalDateTime joinedAt;
}
