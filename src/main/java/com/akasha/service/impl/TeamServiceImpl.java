package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.AddMemberDTO;
import com.akasha.dto.CreateTeamDTO;
import com.akasha.dto.UpdateMemberRoleDTO;
import com.akasha.dto.UpdateTeamDTO;
import com.akasha.audit.AuditAction;
import com.akasha.entity.SysUser;
import com.akasha.entity.Team;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.service.AuditLogService;
import com.akasha.service.TeamService;
import com.akasha.vo.TeamMemberVO;
import com.akasha.vo.TeamVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final SysUserMapper userMapper;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public TeamVO createTeam(CreateTeamDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        // Create team
        Team team = new Team();
        team.setName(dto.getName());
        team.setDescription(dto.getDescription());
        team.setAvatar(dto.getAvatar());
        team.setOwnerId(currentUserId);
        team.setDeleted(0);
        teamMapper.insert(team);

        // Add creator as owner
        TeamMember member = new TeamMember();
        member.setTeamId(team.getId());
        member.setUserId(currentUserId);
        member.setRole(TeamMember.ROLE_OWNER);
        member.setJoinedAt(LocalDateTime.now());
        teamMemberMapper.insert(member);

        return convertToVO(team, member.getRole());
    }

    @Override
    public List<TeamVO> getMyTeams() {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        // Get all teams the user belongs to
        List<TeamMember> memberships = teamMemberMapper.selectList(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getUserId, currentUserId)
        );

        if (memberships.isEmpty()) {
            return List.of();
        }

        List<Long> teamIds = memberships.stream()
                .map(TeamMember::getTeamId)
                .collect(Collectors.toList());

        Map<Long, String> roleMap = memberships.stream()
                .collect(Collectors.toMap(TeamMember::getTeamId, TeamMember::getRole));

        List<Team> teams = teamMapper.selectList(
                new LambdaQueryWrapper<Team>()
                        .in(Team::getId, teamIds)
                        .eq(Team::getDeleted, 0)
        );

        return teams.stream()
                .map(team -> convertToVO(team, roleMap.get(team.getId())))
                .collect(Collectors.toList());
    }

    @Override
    public TeamVO getTeamById(Long teamId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Team team = getTeamOrThrow(teamId);
        TeamMember member = getMemberOrThrow(teamId, currentUserId);

        return convertToVO(team, member.getRole());
    }

    @Override
    @Transactional
    public TeamVO updateTeam(Long teamId, UpdateTeamDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Team team = getTeamOrThrow(teamId);
        TeamMember member = getMemberOrThrow(teamId, currentUserId);

        if (!member.isAdmin()) {
            throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED);
        }

        if (dto.getName() != null) {
            team.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            team.setDescription(dto.getDescription());
        }
        if (dto.getAvatar() != null) {
            team.setAvatar(dto.getAvatar());
        }

        teamMapper.updateById(team);
        return convertToVO(team, member.getRole());
    }

    @Override
    @Transactional
    public void deleteTeam(Long teamId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Team team = getTeamOrThrow(teamId);

        if (!team.getOwnerId().equals(currentUserId)) {
            throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED, "只有团队所有者可以解散团队");
        }

        // Soft delete team
        team.setDeleted(1);
        teamMapper.updateById(team);

        // Delete all members
        teamMemberMapper.delete(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
        );
    }

    @Override
    public List<TeamMemberVO> getTeamMembers(Long teamId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        getTeamOrThrow(teamId);
        getMemberOrThrow(teamId, currentUserId);

        List<TeamMember> members = teamMemberMapper.selectList(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
        );

        List<Long> userIds = members.stream()
                .map(TeamMember::getUserId)
                .collect(Collectors.toList());

        Map<Long, SysUser> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u));

        return members.stream()
                .map(m -> convertToMemberVO(m, userMap.get(m.getUserId())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public TeamMemberVO addMember(Long teamId, AddMemberDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        getTeamOrThrow(teamId);
        TeamMember currentMember = getMemberOrThrow(teamId, currentUserId);

        if (!currentMember.canManageMembers()) {
            throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED, "没有权限邀请成员");
        }

        // Check if user exists
        SysUser user = userMapper.selectById(dto.getUserId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // Check if already a member
        Long count = teamMemberMapper.selectCount(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
                        .eq(TeamMember::getUserId, dto.getUserId())
        );
        if (count > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "用户已是团队成员");
        }

        TeamMember member = new TeamMember();
        member.setTeamId(teamId);
        member.setUserId(dto.getUserId());
        member.setRole(dto.getRole());
        member.setJoinedAt(LocalDateTime.now());
        teamMemberMapper.insert(member);

        auditLogService.record(teamId, null, null, AuditAction.TEAM_INVITE_MEMBER, dto.getUserId(),
                "role=" + dto.getRole());

        return convertToMemberVO(member, user);
    }

    @Override
    @Transactional
    public void removeMember(Long teamId, Long userId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Team team = getTeamOrThrow(teamId);
        TeamMember currentMember = getMemberOrThrow(teamId, currentUserId);

        // Cannot remove owner
        if (team.getOwnerId().equals(userId)) {
            throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED, "不能移除团队所有者");
        }

        // Can remove self, or admin can remove others
        if (!userId.equals(currentUserId) && !currentMember.canManageMembers()) {
            throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED, "没有权限移除成员");
        }

        teamMemberMapper.delete(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
                        .eq(TeamMember::getUserId, userId)
        );

        auditLogService.record(teamId, null, null, AuditAction.TEAM_REMOVE_MEMBER, userId, null);
    }

    @Override
    @Transactional
    public TeamMemberVO updateMemberRole(Long teamId, Long userId, UpdateMemberRoleDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        Team team = getTeamOrThrow(teamId);
        TeamMember currentMember = getMemberOrThrow(teamId, currentUserId);

        if (!currentMember.canManageMembers()) {
            throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED, "没有权限修改角色");
        }

        // Cannot change owner's role
        if (team.getOwnerId().equals(userId)) {
            throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED, "不能修改团队所有者的角色");
        }

        TeamMember targetMember = teamMemberMapper.selectOne(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
                        .eq(TeamMember::getUserId, userId)
        );

        if (targetMember == null) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }

        String oldRole = targetMember.getRole();
        targetMember.setRole(dto.getRole());
        teamMemberMapper.updateById(targetMember);

        auditLogService.record(teamId, null, null, AuditAction.TEAM_UPDATE_MEMBER_ROLE, userId,
                "from=" + oldRole + ",to=" + dto.getRole());

        SysUser user = userMapper.selectById(userId);
        return convertToMemberVO(targetMember, user);
    }

    private Team getTeamOrThrow(Long teamId) {
        Team team = teamMapper.selectOne(
                new LambdaQueryWrapper<Team>()
                        .eq(Team::getId, teamId)
                        .eq(Team::getDeleted, 0)
        );
        if (team == null) {
            throw new BusinessException(ResultCode.TEAM_NOT_FOUND);
        }
        return team;
    }

    private TeamMember getMemberOrThrow(Long teamId, Long userId) {
        TeamMember member = teamMemberMapper.selectOne(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
                        .eq(TeamMember::getUserId, userId)
        );
        if (member == null) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }
        return member;
    }

    private TeamVO convertToVO(Team team, String myRole) {
        TeamVO vo = new TeamVO();
        vo.setId(team.getId());
        vo.setName(team.getName());
        vo.setDescription(team.getDescription());
        vo.setOwnerId(team.getOwnerId());
        vo.setAvatar(team.getAvatar());
        vo.setMyRole(myRole);
        vo.setCreatedAt(team.getCreatedAt());

        // Get owner name
        SysUser owner = userMapper.selectById(team.getOwnerId());
        if (owner != null) {
            vo.setOwnerName(owner.getNickname() != null ? owner.getNickname() : owner.getUsername());
        }

        // Get member count
        Long count = teamMemberMapper.selectCount(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, team.getId())
        );
        vo.setMemberCount(count.intValue());

        return vo;
    }

    private TeamMemberVO convertToMemberVO(TeamMember member, SysUser user) {
        TeamMemberVO vo = new TeamMemberVO();
        vo.setId(member.getId());
        vo.setUserId(member.getUserId());
        vo.setRole(member.getRole());
        vo.setJoinedAt(member.getJoinedAt());

        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }

        return vo;
    }
}
