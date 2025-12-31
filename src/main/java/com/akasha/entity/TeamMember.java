package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("team_member")
public class TeamMember implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long teamId;

    private Long userId;

    private String role;

    private LocalDateTime joinedAt;

    public static final String ROLE_OWNER = "owner";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_MEMBER = "member";
    public static final String ROLE_GUEST = "guest";

    public boolean isOwner() {
        return ROLE_OWNER.equals(role);
    }

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role) || ROLE_OWNER.equals(role);
    }

    public boolean canManageMembers() {
        return isAdmin();
    }

    public boolean canEditContent() {
        return !ROLE_GUEST.equals(role);
    }
}
