package com.akasha.ai.dto;

import lombok.Data;

/**
 * AI request from DocEdit.
 * NOTE: doc content is provided by client so AI can work on unsaved edits.
 */
@Data
public class AiDocRequest {
    /**
     * Task name: CONTINUE/REWRITE/POLISH/SUMMARY/TRANSLATE/TITLE/OUTLINE/EXPLAIN/KEYPOINTS/QA_CITE
     */
    private String task;
    /**
     * Current markdown content in editor.
     */
    private String docContent;
    /**
     * Selected plain text (optional).
     */
    private String selection;
    /**
     * Extra prompt or question.
     */
    private String prompt;
    /**
     * Target language for translation (e.g. "中文"/"English").
     */
    private String targetLang;
}

