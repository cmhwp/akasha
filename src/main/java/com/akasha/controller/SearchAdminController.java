package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.service.SearchAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/search")
@RequiredArgsConstructor
public class SearchAdminController {

    private final SearchAdminService searchAdminService;

    /**
     * Admin-only: rebuild ES index from DB/MinIO.
     */
    @PostMapping("/reindex")
    public Result<com.akasha.search.service.DocSearchService.BulkIndexResult> reindex() {
        return Result.success(searchAdminService.reindexAll());
    }
}
