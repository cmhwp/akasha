package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.service.ExportService;
import com.akasha.service.MinioService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.data.MutableDataSet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportServiceImpl implements ExportService {

    private final DocumentMapper documentMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final MinioService minioService;

    @Override
    public byte[] exportToMarkdown(Long docId) {
        String content = getDocContent(docId);
        return content.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public byte[] exportToPdf(Long docId) {
        String content = getDocContent(docId);

        try {
            // Convert Markdown to HTML
            MutableDataSet options = new MutableDataSet();
            Parser parser = Parser.builder(options).build();
            HtmlRenderer renderer = HtmlRenderer.builder(options).build();
            Node document = parser.parse(content);
            String html = renderer.render(document);

            // Wrap with HTML structure
            String fullHtml = "<!DOCTYPE html><html><head><meta charset='UTF-8'/>" +
                    "<style>body{font-family:Arial,sans-serif;padding:20px;}" +
                    "pre{background:#f5f5f5;padding:10px;}" +
                    "code{background:#f5f5f5;}</style></head><body>" +
                    html + "</body></html>";

            // Use iText to convert HTML to PDF
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            com.itextpdf.html2pdf.HtmlConverter.convertToPdf(fullHtml, outputStream);

            return outputStream.toByteArray();
        } catch (Exception e) {
            log.error("Failed to export PDF", e);
            throw new BusinessException("导出PDF失败: " + e.getMessage());
        }
    }

    @Override
    public byte[] exportToWord(Long docId) {
        String content = getDocContent(docId);
        Document doc = getDocOrThrow(docId);

        try {
            XWPFDocument wordDoc = new XWPFDocument();

            // Add title
            XWPFParagraph titlePara = wordDoc.createParagraph();
            XWPFRun titleRun = titlePara.createRun();
            titleRun.setText(doc.getTitle());
            titleRun.setBold(true);
            titleRun.setFontSize(18);

            // Add content (simple text conversion)
            String[] lines = content.split("\n");
            for (String line : lines) {
                XWPFParagraph para = wordDoc.createParagraph();
                XWPFRun run = para.createRun();

                // Handle headers
                if (line.startsWith("# ")) {
                    run.setText(line.substring(2));
                    run.setBold(true);
                    run.setFontSize(16);
                } else if (line.startsWith("## ")) {
                    run.setText(line.substring(3));
                    run.setBold(true);
                    run.setFontSize(14);
                } else if (line.startsWith("### ")) {
                    run.setText(line.substring(4));
                    run.setBold(true);
                    run.setFontSize(12);
                } else {
                    run.setText(line);
                }
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            wordDoc.write(outputStream);
            wordDoc.close();

            return outputStream.toByteArray();
        } catch (Exception e) {
            log.error("Failed to export Word", e);
            throw new BusinessException("导出Word失败: " + e.getMessage());
        }
    }

    @Override
    public String getDocumentTitle(Long docId) {
        Document doc = getDocOrThrow(docId);
        return doc.getTitle();
    }

    private String getDocContent(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Document doc = getDocOrThrow(docId);
        checkAccess(doc.getKbId(), currentUserId);

        // Prefer published content, fallback to draft
        String contentKey = doc.getPublishedContentKey();
        if (contentKey == null) {
            contentKey = doc.getDraftContentKey();
        }

        if (contentKey == null) {
            return "";
        }

        return minioService.getContent(contentKey);
    }

    private Document getDocOrThrow(Long docId) {
        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        return doc;
    }

    private void checkAccess(Long kbId, Long userId) {
        KnowledgeBase kb = kbMapper.selectById(kbId);
        if (kb == null) {
            throw new BusinessException(ResultCode.KB_NOT_FOUND);
        }

        TeamMember member = teamMemberMapper.selectOne(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, kb.getTeamId())
                        .eq(TeamMember::getUserId, userId)
        );
        if (member == null) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }

        // Enforce KB visibility: private KB is only accessible by KB creator or team admin/owner
        if (kb.isPrivate() && (kb.getCreatedBy() == null || !kb.getCreatedBy().equals(userId)) && !member.isAdmin()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }
    }
}
