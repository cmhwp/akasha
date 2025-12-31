package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.service.DocumentService;
import com.akasha.vo.DocumentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/kbs/{kbId}/trash")
@RequiredArgsConstructor
public class TrashController {

    private final DocumentService documentService;

    @GetMapping("/docs")
    public Result<List<DocumentVO>> listDeletedDocs(@PathVariable Long kbId) {
        return Result.success(documentService.listDeletedDocuments(kbId));
    }
}

