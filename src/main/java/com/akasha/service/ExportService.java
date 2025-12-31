package com.akasha.service;

public interface ExportService {

    byte[] exportToMarkdown(Long docId);

    byte[] exportToPdf(Long docId);

    byte[] exportToWord(Long docId);

    String getDocumentTitle(Long docId);
}
