package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.AddMemberDTO;
import com.akasha.dto.CreateTeamDTO;
import com.akasha.dto.UpdateMemberRoleDTO;
import com.akasha.dto.UpdateTeamDTO;
import com.akasha.service.TeamService;
import com.akasha.vo.TeamMemberVO;
import com.akasha.vo.TeamVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;

    @PostMapping
    public Result<TeamVO> createTeam(@Valid @RequestBody CreateTeamDTO dto) {
        TeamVO teamVO = teamService.createTeam(dto);
        return Result.success(teamVO);
    }

    @GetMapping
    public Result<List<TeamVO>> getMyTeams() {
        List<TeamVO> teams = teamService.getMyTeams();
        return Result.success(teams);
    }

    @GetMapping("/{id}")
    public Result<TeamVO> getTeamById(@PathVariable("id") Long teamId) {
        TeamVO teamVO = teamService.getTeamById(teamId);
        return Result.success(teamVO);
    }

    @PutMapping("/{id}")
    public Result<TeamVO> updateTeam(@PathVariable("id") Long teamId,
                                      @Valid @RequestBody UpdateTeamDTO dto) {
        TeamVO teamVO = teamService.updateTeam(teamId, dto);
        return Result.success(teamVO);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTeam(@PathVariable("id") Long teamId) {
        teamService.deleteTeam(teamId);
        return Result.success();
    }

    @GetMapping("/{id}/members")
    public Result<List<TeamMemberVO>> getTeamMembers(@PathVariable("id") Long teamId) {
        List<TeamMemberVO> members = teamService.getTeamMembers(teamId);
        return Result.success(members);
    }

    @PostMapping("/{id}/members")
    public Result<TeamMemberVO> addMember(@PathVariable("id") Long teamId,
                                           @Valid @RequestBody AddMemberDTO dto) {
        TeamMemberVO member = teamService.addMember(teamId, dto);
        return Result.success(member);
    }

    @DeleteMapping("/{id}/members/{userId}")
    public Result<Void> removeMember(@PathVariable("id") Long teamId,
                                      @PathVariable("userId") Long userId) {
        teamService.removeMember(teamId, userId);
        return Result.success();
    }

    @PutMapping("/{id}/members/{userId}")
    public Result<TeamMemberVO> updateMemberRole(@PathVariable("id") Long teamId,
                                                  @PathVariable("userId") Long userId,
                                                  @Valid @RequestBody UpdateMemberRoleDTO dto) {
        TeamMemberVO member = teamService.updateMemberRole(teamId, userId, dto);
        return Result.success(member);
    }
}
