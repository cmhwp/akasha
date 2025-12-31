package com.akasha.service;

import com.akasha.dto.AddMemberDTO;
import com.akasha.dto.CreateTeamDTO;
import com.akasha.dto.UpdateMemberRoleDTO;
import com.akasha.dto.UpdateTeamDTO;
import com.akasha.vo.TeamMemberVO;
import com.akasha.vo.TeamVO;

import java.util.List;

public interface TeamService {

    TeamVO createTeam(CreateTeamDTO dto);

    List<TeamVO> getMyTeams();

    TeamVO getTeamById(Long teamId);

    TeamVO updateTeam(Long teamId, UpdateTeamDTO dto);

    void deleteTeam(Long teamId);

    List<TeamMemberVO> getTeamMembers(Long teamId);

    TeamMemberVO addMember(Long teamId, AddMemberDTO dto);

    void removeMember(Long teamId, Long userId);

    TeamMemberVO updateMemberRole(Long teamId, Long userId, UpdateMemberRoleDTO dto);
}
