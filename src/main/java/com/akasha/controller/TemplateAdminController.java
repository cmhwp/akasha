package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/templates")
@RequiredArgsConstructor
public class TemplateAdminController {

    private final TemplateService templateService;

    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        SecurityUtils.requireAdmin();
        templateService.approveTemplate(id);
        return Result.success();
    }

    @PutMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @RequestParam(required = false) String reason) {
        SecurityUtils.requireAdmin();
        templateService.rejectTemplate(id, reason);
        return Result.success();
    }
}

