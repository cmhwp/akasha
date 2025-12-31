package com.akasha.ai.controller;

import com.akasha.ai.dto.AiDocRequest;
import com.akasha.ai.dto.AiDocResponse;
import com.akasha.ai.service.AiDocService;
import com.akasha.common.result.Result;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiDocController {

    private final AiDocService aiDocService;
    private final DocumentService documentService;

    @PostMapping("/docs/{docId}/run")
    public Result<AiDocResponse> run(@PathVariable Long docId, @RequestBody AiDocRequest req) {
        // Ensure authenticated
        SecurityUtils.getCurrentUserId();
        // Enforce doc visibility/permission (same rules as viewing a doc).
        documentService.getDocumentById(docId);
        AiDocResponse res = aiDocService.run(req);
        return Result.success(res);
    }
}
