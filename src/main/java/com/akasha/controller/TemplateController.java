package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.CreateTemplateDTO;
import com.akasha.dto.UpdateTemplateDTO;
import com.akasha.service.MinioService;
import com.akasha.service.TemplateService;
import com.akasha.vo.DocumentVO;
import com.akasha.vo.TemplateContentVO;
import com.akasha.vo.TemplateVO;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;
    private final MinioService minioService;

    @GetMapping
    public Result<List<TemplateVO>> getTemplates(@RequestParam(required = false) String category) {
        List<TemplateVO> templates = templateService.getTemplates(category);
        return Result.success(templates);
    }

    @GetMapping("/{id}")
    public Result<TemplateContentVO> getTemplateContent(@PathVariable Long id) {
        TemplateContentVO vo = templateService.getTemplateContent(id);
        return Result.success(vo);
    }

    @PostMapping
    public Result<TemplateVO> createTemplate(@Valid @RequestBody CreateTemplateDTO dto) {
        TemplateVO vo = templateService.createTemplate(dto);
        return Result.success(vo);
    }

    @PutMapping("/{id}")
    public Result<TemplateVO> updateTemplate(@PathVariable Long id, @Valid @RequestBody UpdateTemplateDTO dto) {
        TemplateVO vo = templateService.updateTemplate(id, dto);
        return Result.success(vo);
    }

    @PostMapping(value = "/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<String> uploadCover(@RequestParam("file") MultipartFile file) {
        Long userId = com.akasha.common.utils.SecurityUtils.getCurrentUserId();
        String key = minioService.uploadFile(file, "template-covers/" + userId);
        String url = minioService.getPublicFileUrl(key);
        return Result.success(url);
    }

    @PostMapping("/{id}/create-doc")
    public Result<DocumentVO> createDocFromTemplate(@PathVariable Long id,
                                                     @RequestParam Long kbId,
                                                     @RequestParam(required = false) Long parentCatalogId,
                                                     @RequestParam(required = false) String title) {
        DocumentVO vo = templateService.createDocFromTemplate(id, kbId, parentCatalogId, title);
        return Result.success(vo);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTemplate(@PathVariable Long id) {
        templateService.deleteTemplate(id);
        return Result.success();
    }
}
