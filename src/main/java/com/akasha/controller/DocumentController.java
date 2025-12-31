package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.CreateDocDTO;
import com.akasha.dto.SaveDraftDTO;
import com.akasha.service.DocumentService;
import com.akasha.vo.AttachmentVO;
import com.akasha.vo.DocumentContentVO;
import com.akasha.vo.DocumentVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/docs")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping
    public Result<DocumentVO> createDocument(@Valid @RequestBody CreateDocDTO dto) {
        DocumentVO vo = documentService.createDocument(dto);
        return Result.success(vo);
    }

    @GetMapping("/{id}")
    public Result<DocumentVO> getDocument(@PathVariable Long id) {
        DocumentVO vo = documentService.getDocumentById(id);
        return Result.success(vo);
    }

    @GetMapping("/{id}/draft")
    public Result<DocumentContentVO> getDraftContent(@PathVariable Long id) {
        DocumentContentVO vo = documentService.getDraftContent(id);
        return Result.success(vo);
    }

    @GetMapping("/{id}/published")
    public Result<DocumentContentVO> getPublishedContent(@PathVariable Long id) {
        DocumentContentVO vo = documentService.getPublishedContent(id);
        return Result.success(vo);
    }

    @PutMapping("/{id}/draft")
    public Result<DocumentVO> saveDraft(@PathVariable Long id,
                                         @Valid @RequestBody SaveDraftDTO dto) {
        DocumentVO vo = documentService.saveDraft(id, dto);
        return Result.success(vo);
    }

    @PostMapping("/{id}/publish")
    public Result<DocumentVO> publishDocument(@PathVariable Long id) {
        DocumentVO vo = documentService.publishDocument(id);
        return Result.success(vo);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteDocument(@PathVariable Long id) {
        documentService.deleteDocument(id);
        return Result.success();
    }

    @PutMapping("/{id}/restore")
    public Result<Void> restoreDocument(@PathVariable Long id) {
        documentService.restoreDocument(id);
        return Result.success();
    }

    @DeleteMapping("/{id}/purge")
    public Result<Void> purgeDocument(@PathVariable Long id) {
        documentService.purgeDocument(id);
        return Result.success();
    }

    @GetMapping("/{id}/attachments")
    public Result<List<AttachmentVO>> getAttachments(@PathVariable Long id) {
        List<AttachmentVO> attachments = documentService.getAttachments(id);
        return Result.success(attachments);
    }

    @PostMapping("/{id}/attachments")
    public Result<AttachmentVO> uploadAttachment(@PathVariable Long id,
                                                  @RequestParam("file") MultipartFile file) {
        AttachmentVO vo = documentService.uploadAttachment(id, file);
        return Result.success(vo);
    }

    @DeleteMapping("/attachments/{attachmentId}")
    public Result<Void> deleteAttachment(@PathVariable Long attachmentId) {
        documentService.deleteAttachment(attachmentId);
        return Result.success();
    }
}
