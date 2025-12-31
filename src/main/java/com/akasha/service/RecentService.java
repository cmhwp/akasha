package com.akasha.service;

import com.akasha.vo.RecentDocVO;

import java.util.List;

public interface RecentService {

    List<RecentDocVO> listTeamRecentDocs(Long teamId, int limit);
}

