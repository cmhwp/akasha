package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.AuditLog;
import com.akasha.entity.SysUser;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.AuditLogMapper;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.service.AuditLogService;
import com.akasha.vo.AuditLogVO;
import com.akasha.vo.PageVO;
import com.akasha.vo.UserBasicVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogMapper auditLogMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final SysUserMapper userMapper;

    @Override
    @Transactional
    public void record(Long teamId, Long kbId, Long docId, String action, Long targetUserId, String detail) {
        Long actorUserId = SecurityUtils.getCurrentUserId();
        if (teamId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "teamId不能为空");
        }
        if (action == null || action.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "action不能为空");
        }

        AuditLog log = new AuditLog();
        log.setTeamId(teamId);
        log.setKbId(kbId);
        log.setDocId(docId);
        log.setActorUserId(actorUserId);
        log.setTargetUserId(targetUserId);
        log.setAction(action);
        log.setDetail(detail);
        log.setCreatedAt(LocalDateTime.now());
        auditLogMapper.insert(log);
    }

    @Override
    public PageVO<AuditLogVO> listTeamLogs(Long teamId, long page, long size, String action, Long kbId, Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (teamId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "teamId不能为空");
        }

        TeamMember member = teamMemberMapper.selectOne(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
                        .eq(TeamMember::getUserId, currentUserId)
        );
        if (member == null) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }
        if (!member.isAdmin()) {
            throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED, "没有权限查看审计日志");
        }

        long safePage = Math.max(1, page);
        long safeSize = Math.min(Math.max(1, size), 200);

        LambdaQueryWrapper<AuditLog> query = new LambdaQueryWrapper<AuditLog>()
                .eq(AuditLog::getTeamId, teamId)
                .orderByDesc(AuditLog::getCreatedAt)
                .orderByDesc(AuditLog::getId);
        if (action != null && !action.isBlank()) {
            query.eq(AuditLog::getAction, action);
        }
        if (kbId != null) {
            query.eq(AuditLog::getKbId, kbId);
        }
        if (docId != null) {
            query.eq(AuditLog::getDocId, docId);
        }

        Page<AuditLog> p = new Page<>(safePage, safeSize);
        Page<AuditLog> result = auditLogMapper.selectPage(p, query);

        Set<Long> userIds = result.getRecords().stream()
                // List.of() does not accept nulls; targetUserId is frequently null.
                .flatMap(r -> Stream.of(r.getActorUserId(), r.getTargetUserId()))
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());

        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() :
                userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, u -> u));

        PageVO<AuditLogVO> vo = new PageVO<>();
        vo.setPage(result.getCurrent());
        vo.setSize(result.getSize());
        vo.setTotal(result.getTotal());
        vo.setRecords(result.getRecords().stream().map(r -> toVO(r, userMap)).toList());
        return vo;
    }

    private AuditLogVO toVO(AuditLog log, Map<Long, SysUser> userMap) {
        AuditLogVO vo = new AuditLogVO();
        vo.setId(log.getId());
        vo.setTeamId(log.getTeamId());
        vo.setKbId(log.getKbId());
        vo.setDocId(log.getDocId());
        vo.setAction(log.getAction());
        vo.setDetail(log.getDetail());
        vo.setCreatedAt(log.getCreatedAt());

        SysUser actor = userMap.get(log.getActorUserId());
        if (actor != null) {
            vo.setActor(toUserBasic(actor));
        }
        if (log.getTargetUserId() != null) {
            SysUser target = userMap.get(log.getTargetUserId());
            if (target != null) {
                vo.setTarget(toUserBasic(target));
            }
        }
        return vo;
    }

    private UserBasicVO toUserBasic(SysUser user) {
        UserBasicVO vo = new UserBasicVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        return vo;
    }
}
