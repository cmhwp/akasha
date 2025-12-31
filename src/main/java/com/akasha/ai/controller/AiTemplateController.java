package com.akasha.ai.controller;

import com.akasha.ai.dto.AiTemplateGenerateRequest;
import com.akasha.ai.dto.AiTemplateGenerateResponse;
import com.akasha.ai.dto.AiTemplateReviewRequest;
import com.akasha.ai.dto.AiTemplateReviewResponse;
import com.akasha.ai.service.AiTemplateService;
import com.akasha.common.result.Result;
import com.akasha.common.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai/templates")
@RequiredArgsConstructor
public class AiTemplateController {

    private final AiTemplateService aiTemplateService;

    @PostMapping("/generate")
    public Result<AiTemplateGenerateResponse> generate(@RequestBody AiTemplateGenerateRequest req) {
        SecurityUtils.getCurrentUserId();
        return Result.success(aiTemplateService.generate(req));
    }

    @PostMapping("/review")
    public Result<AiTemplateReviewResponse> review(@RequestBody AiTemplateReviewRequest req) {
        SecurityUtils.getCurrentUserId();
        return Result.success(aiTemplateService.review(req));
    }
}

