package com.akasha.controller;

import com.akasha.service.ExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/docs/{id}/export")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

    @GetMapping("/markdown")
    public ResponseEntity<byte[]> exportMarkdown(@PathVariable Long id) {
        byte[] content = exportService.exportToMarkdown(id);
        String title = exportService.getDocumentTitle(id);
        String filename = URLEncoder.encode(title + ".md", StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/markdown; charset=utf-8"))
                .body(content);
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        byte[] content = exportService.exportToPdf(id);
        String title = exportService.getDocumentTitle(id);
        String filename = URLEncoder.encode(title + ".pdf", StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }

    @GetMapping("/word")
    public ResponseEntity<byte[]> exportWord(@PathVariable Long id) {
        byte[] content = exportService.exportToWord(id);
        String title = exportService.getDocumentTitle(id);
        String filename = URLEncoder.encode(title + ".docx", StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(content);
    }
}
