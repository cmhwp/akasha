package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.service.SearchStatusService;
import com.akasha.vo.SearchStatusVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/search")
@RequiredArgsConstructor
public class SearchStatusAdminController {

    private final SearchStatusService searchStatusService;

    @GetMapping("/status")
    public Result<SearchStatusVO> status() {
        return Result.success(searchStatusService.status());
    }
}

