package com.akasha.controller;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.Result;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.Team;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.TeamMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.vo.TeamCapabilitiesVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teams/{teamId}/capabilities")
@RequiredArgsConstructor
public class TeamCapabilityController {

    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;

    @GetMapping
    public Result<TeamCapabilitiesVO> getTeamCapabilities(@PathVariable Long teamId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (teamId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "teamId不能为空");
        }

        Team team = teamMapper.selectOne(new LambdaQueryWrapper<Team>()
                .eq(Team::getId, teamId)
                .eq(Team::getDeleted, 0));
        if (team == null) {
            throw new BusinessException(ResultCode.TEAM_NOT_FOUND);
        }

        TeamMember member = teamMemberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, currentUserId));
        if (member == null) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }

        TeamCapabilitiesVO vo = new TeamCapabilitiesVO();
        vo.setTeamId(teamId);
        vo.setMyRole(member.getRole());

        boolean isAdmin = member.isAdmin();
        boolean isOwner = team.getOwnerId() != null && team.getOwnerId().equals(currentUserId);

        vo.setCanManageTeam(isAdmin);
        vo.setCanDeleteTeam(isOwner);
        vo.setCanManageMembers(member.canManageMembers());
        vo.setCanCreateKb(member.canEditContent());
        vo.setCanViewAuditLogs(isAdmin);
        return Result.success(vo);
    }
}

