package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.service.AuditLogService;
import com.akasha.vo.AuditLogVO;
import com.akasha.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teams/{teamId}/audit-logs")
@RequiredArgsConstructor
public class TeamAuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public Result<PageVO<AuditLogVO>> listTeamAuditLogs(@PathVariable Long teamId,
                                                        @RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "50") long size,
                                                        @RequestParam(required = false) String action,
                                                        @RequestParam(required = false) Long kbId,
                                                        @RequestParam(required = false) Long docId) {
        return Result.success(auditLogService.listTeamLogs(teamId, page, size, action, kbId, docId));
    }
}

