package com.akasha.vo;

import lombok.Data;

@Data
public class TeamCapabilitiesVO {

    private Long teamId;
    private String myRole;

    private boolean canManageTeam;
    private boolean canDeleteTeam;
    private boolean canManageMembers;
    private boolean canCreateKb;
    private boolean canViewAuditLogs;
}

