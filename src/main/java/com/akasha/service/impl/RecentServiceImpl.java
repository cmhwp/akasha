package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.Team;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.TeamMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.service.RecentService;
import com.akasha.vo.RecentDocVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecentServiceImpl implements RecentService {

    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final DocumentMapper documentMapper;

    @Override
    public List<RecentDocVO> listTeamRecentDocs(Long teamId, int limit) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (teamId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "teamId不能为空");
        }

        int safeLimit = Math.min(Math.max(limit, 1), 50);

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

        List<KnowledgeBase> kbs = kbMapper.selectList(new LambdaQueryWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getTeamId, teamId)
                .eq(KnowledgeBase::getDeleted, 0));

        List<KnowledgeBase> accessibleKbs = kbs.stream()
                .filter(kb -> kb.isTeamVisible()
                        || (kb.getCreatedBy() != null && kb.getCreatedBy().equals(currentUserId))
                        || member.isAdmin())
                .toList();

        Set<Long> kbIds = accessibleKbs.stream().map(KnowledgeBase::getId).collect(Collectors.toSet());
        if (kbIds.isEmpty()) {
            return List.of();
        }

        Map<Long, KnowledgeBase> kbMap = accessibleKbs.stream().collect(Collectors.toMap(KnowledgeBase::getId, kb -> kb));

        List<Document> docs = documentMapper.selectList(new LambdaQueryWrapper<Document>()
                .in(Document::getKbId, kbIds)
                .eq(Document::getDeleted, 0)
                .orderByDesc(Document::getUpdatedAt)
                .last("LIMIT " + safeLimit));

        return docs.stream().map(doc -> {
            RecentDocVO vo = new RecentDocVO();
            vo.setDocId(doc.getId());
            vo.setKbId(doc.getKbId());
            KnowledgeBase kb = kbMap.get(doc.getKbId());
            vo.setKbName(kb != null ? kb.getName() : null);
            vo.setTitle(doc.getTitle());
            vo.setUpdatedAt(doc.getUpdatedAt());
            vo.setDraftUpdatedAt(doc.getDraftUpdatedAt());
            return vo;
        }).toList();
    }
}

