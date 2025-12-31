package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.service.RecentService;
import com.akasha.vo.RecentDocVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teams/{teamId}/recent")
@RequiredArgsConstructor
public class RecentController {

    private final RecentService recentService;

    @GetMapping("/docs")
    public Result<List<RecentDocVO>> listRecentDocs(@PathVariable Long teamId,
                                                    @RequestParam(defaultValue = "12") int limit) {
        return Result.success(recentService.listTeamRecentDocs(teamId, limit));
    }
}

