package com.akasha.service;

import com.akasha.vo.AuditLogVO;
import com.akasha.vo.PageVO;

public interface AuditLogService {

    void record(Long teamId, Long kbId, Long docId, String action, Long targetUserId, String detail);

    PageVO<AuditLogVO> listTeamLogs(Long teamId, long page, long size, String action, Long kbId, Long docId);
}

