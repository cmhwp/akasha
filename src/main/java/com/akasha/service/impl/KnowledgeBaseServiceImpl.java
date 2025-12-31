package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.CreateKbDTO;
import com.akasha.dto.UpdateKbDTO;
import com.akasha.entity.Catalog;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.SysUser;
import com.akasha.entity.Team;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.CatalogMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.service.KnowledgeBaseService;
import com.akasha.vo.KnowledgeBaseVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {

    private final KnowledgeBaseMapper kbMapper;
    private final CatalogMapper catalogMapper;
    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final SysUserMapper userMapper;

    @Override
    @Transactional
    public KnowledgeBaseVO createKb(CreateKbDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        // Check team membership
        TeamMember member = checkTeamMembership(dto.getTeamId(), currentUserId);
        if (!member.canEditContent()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED, "guest 无权限创建知识库");
        }

        KnowledgeBase kb = new KnowledgeBase();
        kb.setTeamId(dto.getTeamId());
        kb.setName(dto.getName());
        kb.setDescription(dto.getDescription());
        kb.setVisibility(dto.getVisibility());
        kb.setCreatedBy(currentUserId);
        kb.setDeleted(0);
        kbMapper.insert(kb);

        return convertToVO(kb);
    }

    @Override
    public List<KnowledgeBaseVO> getKbsByTeamId(Long teamId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        // Check team membership
        TeamMember member = checkTeamMembership(teamId, currentUserId);

        List<KnowledgeBase> kbs = kbMapper.selectList(
                new LambdaQueryWrapper<KnowledgeBase>()
                        .eq(KnowledgeBase::getTeamId, teamId)
                        .eq(KnowledgeBase::getDeleted, 0)
                        .orderByDesc(KnowledgeBase::getCreatedAt)
        );

        return kbs.stream()
                .filter(kb -> canAccessKb(kb, member))
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    public KnowledgeBaseVO getKbById(Long kbId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        KnowledgeBase kb = getKbOrThrow(kbId);
        TeamMember member = checkTeamMembership(kb.getTeamId(), currentUserId);

        if (!canAccessKb(kb, member)) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        return convertToVO(kb);
    }

    @Override
    @Transactional
    public KnowledgeBaseVO updateKb(Long kbId, UpdateKbDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        KnowledgeBase kb = getKbOrThrow(kbId);
        TeamMember member = checkTeamMembership(kb.getTeamId(), currentUserId);

        // Only admin or creator can update
        if (!member.isAdmin() && !kb.getCreatedBy().equals(currentUserId)) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        if (dto.getName() != null) {
            kb.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            kb.setDescription(dto.getDescription());
        }
        if (dto.getVisibility() != null) {
            kb.setVisibility(dto.getVisibility());
        }

        kbMapper.updateById(kb);
        return convertToVO(kb);
    }

    @Override
    @Transactional
    public void deleteKb(Long kbId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        KnowledgeBase kb = getKbOrThrow(kbId);
        TeamMember member = checkTeamMembership(kb.getTeamId(), currentUserId);

        // Only admin or creator can delete
        if (!member.isAdmin() && !kb.getCreatedBy().equals(currentUserId)) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        // Soft delete knowledge base
        kb.setDeleted(1);
        kbMapper.updateById(kb);

        // Soft delete all catalogs
        catalogMapper.update(null,
                new LambdaUpdateWrapper<Catalog>()
                        .eq(Catalog::getKbId, kbId)
                        .set(Catalog::getDeleted, 1)
        );
    }

    private TeamMember checkTeamMembership(Long teamId, Long userId) {
        Team team = teamMapper.selectOne(
                new LambdaQueryWrapper<Team>()
                        .eq(Team::getId, teamId)
                        .eq(Team::getDeleted, 0)
        );
        if (team == null) {
            throw new BusinessException(ResultCode.TEAM_NOT_FOUND);
        }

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

    private KnowledgeBase getKbOrThrow(Long kbId) {
        KnowledgeBase kb = kbMapper.selectOne(
                new LambdaQueryWrapper<KnowledgeBase>()
                        .eq(KnowledgeBase::getId, kbId)
                        .eq(KnowledgeBase::getDeleted, 0)
        );
        if (kb == null) {
            throw new BusinessException(ResultCode.KB_NOT_FOUND);
        }
        return kb;
    }

    private boolean canAccessKb(KnowledgeBase kb, TeamMember member) {
        // Team visible or public
        if (kb.isTeamVisible()) {
            return true;
        }
        // Private: only creator or admin can access
        return kb.getCreatedBy().equals(member.getUserId()) || member.isAdmin();
    }

    private KnowledgeBaseVO convertToVO(KnowledgeBase kb) {
        KnowledgeBaseVO vo = new KnowledgeBaseVO();
        vo.setId(kb.getId());
        vo.setTeamId(kb.getTeamId());
        vo.setName(kb.getName());
        vo.setDescription(kb.getDescription());
        vo.setVisibility(kb.getVisibility());
        vo.setCreatedBy(kb.getCreatedBy());
        vo.setCreatedAt(kb.getCreatedAt());
        vo.setUpdatedAt(kb.getUpdatedAt());

        // Get team name
        Team team = teamMapper.selectById(kb.getTeamId());
        if (team != null) {
            vo.setTeamName(team.getName());
        }

        // Get creator name
        SysUser creator = userMapper.selectById(kb.getCreatedBy());
        if (creator != null) {
            vo.setCreatorName(creator.getNickname() != null ? creator.getNickname() : creator.getUsername());
        }

        // Get document count
        Long docCount = catalogMapper.selectCount(
                new LambdaQueryWrapper<Catalog>()
                        .eq(Catalog::getKbId, kb.getId())
                        .eq(Catalog::getType, Catalog.TYPE_DOCUMENT)
                        .eq(Catalog::getDeleted, 0)
        );
        vo.setDocCount(docCount.intValue());

        return vo;
    }
}
