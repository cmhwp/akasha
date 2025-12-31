package com.akasha.ai.service;

import com.akasha.ai.KimiChatClient;
import com.akasha.ai.dto.AiDocRequest;
import com.akasha.ai.dto.AiDocResponse;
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
public class AiDocService {

    private final KimiChatClient kimi;
    private final ObjectMapper objectMapper;

    public AiDocResponse run(AiDocRequest req) {
        if (req == null) throw new BusinessException(ResultCode.PARAM_ERROR, "body不能为空");
        String task = req.getTask() != null ? req.getTask().trim().toUpperCase() : "";
        String doc = req.getDocContent() != null ? req.getDocContent() : "";
        String sel = req.getSelection() != null ? req.getSelection() : "";
        String prompt = req.getPrompt() != null ? req.getPrompt().trim() : "";
        String targetLang = req.getTargetLang() != null ? req.getTargetLang().trim() : "";

        if (doc.length() > 250_000) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "文档过大，请分段处理");
        }

        String system = "你是一个中文为主的写作与知识助手，输出使用 Markdown。";
        String user;

        switch (task) {
            case "CONTINUE" -> user = """
                    基于以下 Markdown 文档内容续写，保持原有语气与结构。
                    如果用户给了额外要求，请优先满足。

                    [文档]
                    %s

                    [额外要求]
                    %s
                    """.formatted(doc, prompt);
            case "REWRITE" -> {
                String input = !sel.isBlank() ? sel : doc;
                user = """
                        对以下内容进行“改写”，保持原意但表达更自然清晰；输出为 Markdown。
                        额外要求（可为空）也请满足。

                        [内容]
                        %s

                        [额外要求]
                        %s
                        """.formatted(input, prompt);
            }
            case "POLISH" -> {
                String input = !sel.isBlank() ? sel : doc;
                user = """
                        对以下内容进行“润色”，提升可读性与专业度，不要改变事实含义；输出为 Markdown。
                        如有额外要求请遵循。

                        [内容]
                        %s

                        [额外要求]
                        %s
                        """.formatted(input, prompt);
            }
            case "SUMMARY" -> user = """
                    总结以下 Markdown 文档，输出：
                    1) 一句话摘要
                    2) 5-10 条要点
                    3) 可能的下一步行动（如适用）

                    [文档]
                    %s
                    """.formatted(doc);
            case "TRANSLATE" -> {
                String input = !sel.isBlank() ? sel : doc;
                String lang = !targetLang.isBlank() ? targetLang : "中文";
                user = """
                        将以下内容翻译为 %s，保留 Markdown 结构（标题/列表/代码块等）。

                        [内容]
                        %s
                        """.formatted(lang, input);
            }
            case "TITLE" -> user = """
                    为下面的 Markdown 文档生成 5 个中文标题候选，每行一个，不要编号。

                    [文档]
                    %s
                    """.formatted(doc);
            case "OUTLINE" -> user = """
                    为下面的 Markdown 文档生成一个清晰的大纲（Markdown 标题层级 + 列表），并给出每部分应包含的要点。

                    [文档]
                    %s
                    """.formatted(doc);
            case "EXPLAIN" -> {
                if (sel.isBlank()) throw new BusinessException(ResultCode.PARAM_ERROR, "请先选中文本");
                user = """
                        解释下面选中文本的含义，必要时给一个例子，输出为 Markdown。

                        [选中文本]
                        %s
                        """.formatted(sel);
            }
            case "KEYPOINTS" -> {
                if (sel.isBlank()) throw new BusinessException(ResultCode.PARAM_ERROR, "请先选中文本");
                user = """
                        提炼下面选中文本的要点（5-10 条），输出为 Markdown 列表。

                        [选中文本]
                        %s
                        """.formatted(sel);
            }
            case "QA_CITE" -> {
                if (prompt.isBlank()) throw new BusinessException(ResultCode.PARAM_ERROR, "请输入问题");
                system = system + " 你需要严格输出 JSON（不要 Markdown、不要多余文本）。";
                user = """
                        基于给定文档回答用户问题，并提供引用片段。
                        输出 JSON 格式如下：
                        {"answer":"...","citations":[{"quote":"..."}]}
                        - quote 必须是文档中的原文连续片段（尽量短，20-120 字）
                        - citations 至少 1 条（若确实无法引用，返回空数组）

                        [问题]
                        %s

                        [文档]
                        %s
                        """.formatted(prompt, doc);
            }
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "未知 task: " + task);
        }

        String raw = kimi.chat(List.of(
                KimiChatClient.ChatMessage.system(system),
                KimiChatClient.ChatMessage.user(user)
        ), 0.3, 1200);

        AiDocResponse out = new AiDocResponse();
        if (!"QA_CITE".equals(task)) {
            out.setOutput(raw != null ? raw.trim() : "");
            out.setCitations(List.of());
            return out;
        }

        // QA with citations: best-effort parse.
        String answer = raw != null ? raw.trim() : "";
        List<AiDocResponse.Citation> citations = new ArrayList<>();
        try {
            JsonNode node = objectMapper.readTree(answer);
            JsonNode a = node.get("answer");
            if (a != null && a.isTextual()) {
                out.setOutput(a.asText());
            } else {
                out.setOutput("");
            }
            JsonNode cs = node.get("citations");
            if (cs != null && cs.isArray()) {
                for (JsonNode c : cs) {
                    if (c == null) continue;
                    JsonNode q = c.get("quote");
                    if (q == null || !q.isTextual()) continue;
                    String quote = q.asText();
                    if (quote == null || quote.isBlank()) continue;
                    AiDocResponse.Citation ci = new AiDocResponse.Citation();
                    ci.setQuote(quote);
                    int idx = doc.indexOf(quote);
                    if (idx >= 0) {
                        ci.setStart(idx);
                        ci.setEnd(idx + quote.length());
                    }
                    citations.add(ci);
                }
            }
        } catch (Exception e) {
            // Fallback: treat whole as answer.
            out.setOutput(answer);
        }
        out.setCitations(citations);
        return out;
    }
}

