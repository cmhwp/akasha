package com.akasha.ai.service;

import com.akasha.ai.KimiChatClient;
import com.akasha.ai.dto.AiTemplateGenerateRequest;
import com.akasha.ai.dto.AiTemplateGenerateResponse;
import com.akasha.ai.dto.AiTemplateReviewRequest;
import com.akasha.ai.dto.AiTemplateReviewResponse;
import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiTemplateService {

    private final KimiChatClient kimi;
    private final ObjectMapper objectMapper;

    public AiTemplateGenerateResponse generate(AiTemplateGenerateRequest req) {
        if (req == null) throw new BusinessException(ResultCode.PARAM_ERROR, "body不能为空");
        String idea = req.getIdea() != null ? req.getIdea().trim() : "";
        if (idea.isBlank()) throw new BusinessException(ResultCode.PARAM_ERROR, "idea不能为空");

        String system = "你是一个擅长制作 Markdown 模板的产品文档助手。你必须输出严格 JSON（不要 Markdown、不要多余文本）。";
        String cats = req.getCategories() == null ? "" : String.join("、", req.getCategories());
        String user = """
                需求：%s

                请输出 JSON：
                {
                  "name": "模板名称(中文)",
                  "description": "一句话描述",
                  "category": "从已有分类中选择最合适的一个；若没有合适则给出一个新分类名",
                  "tags": ["标签1","标签2","标签3"],
                  "coverCopy": "用于模板封面的短文案(10-20字)",
                  "markdown": "模板 Markdown 内容（包含占位符）"
                }

                规则：
                - markdown 使用清晰标题层级（# 作为标题），并包含占位符，格式建议：{{字段名}}
                - 尽量提供可复用结构：说明、填写区块、示例（可选）
                - 已有分类（可空）：%s
                """.formatted(idea, cats);

        String raw = kimi.chat(List.of(
                KimiChatClient.ChatMessage.system(system),
                KimiChatClient.ChatMessage.user(user)
        ), 0.3, 1400);

        return parseGenerate(raw);
    }

    public AiTemplateReviewResponse review(AiTemplateReviewRequest req) {
        if (req == null) throw new BusinessException(ResultCode.PARAM_ERROR, "body不能为空");
        String md = req.getMarkdown() != null ? req.getMarkdown() : "";
        if (md.isBlank()) throw new BusinessException(ResultCode.PARAM_ERROR, "markdown不能为空");

        String system = "你是 Markdown 模板审核与质量检查助手。你必须输出严格 JSON（不要 Markdown、不要多余文本）。";
        String cats = req.getCategories() == null ? "" : String.join("、", req.getCategories());
        String user = """
                请对下面模板进行质量检查，并输出 JSON：
                {
                  "score": 0-100,
                  "issues": ["问题1","问题2"...],
                  "placeholderSuggestions": ["建议的占位符字段1","字段2"...],
                  "suggestedCategory": "最合适分类（可从已有分类中选）",
                  "suggestedTags": ["标签1","标签2"...],
                  "coverCopy": "封面短文案(10-20字)"
                }

                检查点：
                - 标题层级是否合理（不要跳级）
                - 是否缺少关键段落（简介/说明/填写区块）
                - 占位符是否明确（建议 {{field_name}}），是否缺少常用字段
                - 用词是否清晰、可操作

                已有分类（可空）：%s

                [模板 Markdown]
                %s
                """.formatted(cats, md);

        String raw = kimi.chat(List.of(
                KimiChatClient.ChatMessage.system(system),
                KimiChatClient.ChatMessage.user(user)
        ), 0.2, 900);

        return parseReview(raw);
    }

    private AiTemplateGenerateResponse parseGenerate(String raw) {
        try {
            JsonNode n = objectMapper.readTree(raw != null ? raw.trim() : "{}");
            AiTemplateGenerateResponse res = new AiTemplateGenerateResponse();
            res.setName(text(n, "name"));
            res.setDescription(text(n, "description"));
            res.setCategory(text(n, "category"));
            res.setCoverCopy(text(n, "coverCopy"));
            res.setMarkdown(text(n, "markdown"));
            res.setTags(textArray(n, "tags"));
            return res;
        } catch (Exception e) {
            AiTemplateGenerateResponse fallback = new AiTemplateGenerateResponse();
            fallback.setMarkdown(raw != null ? raw.trim() : "");
            fallback.setTags(List.of());
            return fallback;
        }
    }

    private AiTemplateReviewResponse parseReview(String raw) {
        try {
            JsonNode n = objectMapper.readTree(raw != null ? raw.trim() : "{}");
            AiTemplateReviewResponse res = new AiTemplateReviewResponse();
            JsonNode score = n.get("score");
            res.setScore(score != null && score.isNumber() ? score.asInt() : null);
            res.setIssues(textArray(n, "issues"));
            res.setPlaceholderSuggestions(textArray(n, "placeholderSuggestions"));
            res.setSuggestedCategory(text(n, "suggestedCategory"));
            res.setSuggestedTags(textArray(n, "suggestedTags"));
            res.setCoverCopy(text(n, "coverCopy"));
            return res;
        } catch (Exception e) {
            AiTemplateReviewResponse fallback = new AiTemplateReviewResponse();
            fallback.setIssues(List.of("AI 返回解析失败，请重试"));
            fallback.setSuggestedTags(List.of());
            fallback.setPlaceholderSuggestions(List.of());
            return fallback;
        }
    }

    private static String text(JsonNode node, String key) {
        if (node == null) return null;
        JsonNode v = node.get(key);
        if (v == null || v.isNull()) return null;
        return v.asText(null);
    }

    private static List<String> textArray(JsonNode node, String key) {
        if (node == null) return List.of();
        JsonNode arr = node.get(key);
        if (arr == null || !arr.isArray()) return List.of();
        List<String> out = new ArrayList<>();
        for (JsonNode x : arr) {
            if (x != null && x.isTextual()) {
                String s = x.asText();
                if (s != null && !s.isBlank()) out.add(s);
            }
        }
        return out;
    }
}

