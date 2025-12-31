package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.SearchDTO;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.search.service.DocSearchService;
import com.akasha.vo.SearchResultVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final DocSearchService searchService;
    private final TeamMemberMapper teamMemberMapper;
    private final KnowledgeBaseMapper kbMapper;

    @GetMapping
    public Result<SearchResultVO> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long kbId,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size
    ) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        // Get user's accessible teams
        List<TeamMember> memberships = teamMemberMapper.selectList(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getUserId, currentUserId)
        );
        List<Long> accessibleTeamIds = memberships.stream()
                .map(TeamMember::getTeamId)
                .collect(Collectors.toList());

        if (teamId != null && !accessibleTeamIds.contains(teamId)) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }

        // Enforce KB visibility in search to avoid leaking private KB docs within the same team.
        Map<Long, TeamMember> membershipMap = memberships.stream()
                .collect(Collectors.toMap(TeamMember::getTeamId, m -> m));

        List<Long> accessibleKbIds = accessibleTeamIds.isEmpty() ? List.of() :
                kbMapper.selectList(
                        new LambdaQueryWrapper<KnowledgeBase>()
                                .in(KnowledgeBase::getTeamId, accessibleTeamIds)
                                .eq(KnowledgeBase::getDeleted, 0)
                ).stream()
                        .filter(kb -> {
                            TeamMember m = membershipMap.get(kb.getTeamId());
                            if (m == null) return false;
                            if (kb.isTeamVisible()) return true;
                            return kb.getCreatedBy() != null
                                    && (kb.getCreatedBy().equals(currentUserId) || m.isAdmin());
                        })
                        .map(KnowledgeBase::getId)
                        .collect(Collectors.toList());

        if (kbId != null && !accessibleKbIds.contains(kbId)) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        // Build search DTO
        SearchDTO dto = SearchDTO.builder()
                .keyword(q)
                .kbId(kbId)
                .teamId(teamId)
                .status(status)
                .page(page)
                .size(size)
                .build();

        SearchResultVO result = searchService.search(dto, accessibleKbIds);
        return Result.success(result);
    }
}
