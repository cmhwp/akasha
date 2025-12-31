package com.akasha.ai.controller;

import com.akasha.ai.dto.AiKbQaRequest;
import com.akasha.ai.dto.AiKbQaResponse;
import com.akasha.ai.dto.AiSearchRequest;
import com.akasha.ai.service.AiSearchService;
import com.akasha.common.result.Result;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.vo.SearchResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiSearchController {

    private final AiSearchService aiSearchService;

    @PostMapping("/search/semantic")
    public Result<SearchResultVO> semantic(@RequestBody AiSearchRequest req) {
        SecurityUtils.getCurrentUserId();
        return Result.success(aiSearchService.semanticSearch(req));
    }

    @PostMapping("/kbs/{kbId}/qa")
    public Result<AiKbQaResponse> kbQa(@PathVariable Long kbId, @RequestBody AiKbQaRequest req) {
        SecurityUtils.getCurrentUserId();
        return Result.success(aiSearchService.kbQa(kbId, req));
    }
}

