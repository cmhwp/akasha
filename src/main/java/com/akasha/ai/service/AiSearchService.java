package com.akasha.ai.service;

import com.akasha.ai.KimiChatClient;
import com.akasha.ai.dto.AiKbQaRequest;
import com.akasha.ai.dto.AiKbQaResponse;
import com.akasha.ai.dto.AiSearchRequest;
import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.SearchDTO;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.search.service.DocSearchService;
import com.akasha.service.DocumentService;
import com.akasha.vo.DocumentContentVO;
import com.akasha.vo.SearchResultVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiSearchService {

    private final DocSearchService searchService;
    private final TeamMemberMapper teamMemberMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final DocumentService documentService;
    private final KimiChatClient kimi;
    private final ObjectMapper objectMapper;

    public SearchResultVO semanticSearch(AiSearchRequest req) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (req == null) throw new BusinessException(ResultCode.PARAM_ERROR, "body不能为空");
        String q = req.getQ() != null ? req.getQ().trim() : "";
        if (!StringUtils.hasText(q)) {
            return SearchResultVO.builder().total(0L).hits(List.of()).build();
        }

        Access access = computeAccess(currentUserId);
        if (req.getTeamId() != null && !access.accessibleTeamIds.contains(req.getTeamId())) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }
        if (req.getKbId() != null && !access.accessibleKbIds.contains(req.getKbId())) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        int size = req.getSize() != null ? Math.min(Math.max(req.getSize(), 1), 20) : 10;

        SearchDTO dto = SearchDTO.builder()
                .keyword(q)
                .kbId(req.getKbId())
                .teamId(req.getTeamId())
                .status(req.getStatus())
                .page(1)
                .size(size)
                .build();

        SearchResultVO base = searchService.search(dto, access.accessibleKbIds);
        if (base.getHits() != null && !base.getHits().isEmpty()) {
            return base;
        }

        // No results => use AI to expand query and retry.
        List<String> expansions = expandQueries(q);
        if (expansions.isEmpty()) return base;

        Map<Long, SearchResultVO.SearchHit> merged = new LinkedHashMap<>();
        for (String alt : expansions) {
            if (!StringUtils.hasText(alt)) continue;
            SearchDTO dto2 = SearchDTO.builder()
                    .keyword(alt)
                    .kbId(req.getKbId())
                    .teamId(req.getTeamId())
                    .status(req.getStatus())
                    .page(1)
                    .size(size)
                    .build();
            SearchResultVO r = searchService.search(dto2, access.accessibleKbIds);
            if (r.getHits() == null) continue;
            for (SearchResultVO.SearchHit h : r.getHits()) {
                if (h == null || h.getId() == null) continue;
                merged.putIfAbsent(h.getId(), h);
                if (merged.size() >= size) break;
            }
            if (merged.size() >= size) break;
        }

        List<SearchResultVO.SearchHit> hits = new ArrayList<>(merged.values());
        // If highlight empty, add a short AI snippet to `highlight` for better UX.
        fillAiSnippets(q, hits);

        return SearchResultVO.builder()
                .total((long) hits.size())
                .hits(hits)
                .build();
    }

    public AiKbQaResponse kbQa(Long kbId, AiKbQaRequest req) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (kbId == null) throw new BusinessException(ResultCode.PARAM_ERROR, "kbId不能为空");
        if (req == null) throw new BusinessException(ResultCode.PARAM_ERROR, "body不能为空");
        String question = req.getQuestion() != null ? req.getQuestion().trim() : "";
        if (!StringUtils.hasText(question)) throw new BusinessException(ResultCode.PARAM_ERROR, "question不能为空");

        Access access = computeAccess(currentUserId);
        if (!access.accessibleKbIds.contains(kbId)) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }

        SearchDTO dto = SearchDTO.builder()
                .keyword(question)
                .kbId(kbId)
                .page(1)
                .size(5)
                .build();
        SearchResultVO search = searchService.search(dto, access.accessibleKbIds);
        List<SearchResultVO.SearchHit> hits = search.getHits() != null ? search.getHits() : List.of();

        // Fetch small context from top docs.
        List<DocCtx> ctx = new ArrayList<>();
        for (SearchResultVO.SearchHit h : hits) {
            if (h == null || h.getId() == null) continue;
            if (ctx.size() >= 3) break;
            String content = loadDocContentBestEffort(h.getId(), h.getStatus());
            if (!StringUtils.hasText(content)) continue;
            ctx.add(new DocCtx(h.getId(), h.getTitle(), trimTo(content, 5000)));
        }

        String system = "你是一个基于知识库文档进行问答的助手。你必须输出严格 JSON（不要 Markdown、不要多余文本）。";
        StringBuilder docs = new StringBuilder();
        for (DocCtx d : ctx) {
            docs.append("\n[docId=").append(d.docId).append(" title=").append(d.title).append("]\n");
            docs.append(d.content).append("\n");
        }
        String user = """
                基于给定文档回答问题，并提供引用。
                输出 JSON 格式：
                {
                  "answer": "回答（尽量简洁准确）",
                  "citations": [
                    {"docId": 1, "quote": "来自文档的原文连续片段", "title": "可选：文档标题"}
                  ]
                }
                - citations 至少 1 条（若确实无法引用，返回空数组）
                - quote 必须来自给定文档原文（20-160字）

                [问题]
                %s

                [文档集合]
                %s
                """.formatted(question, docs);

        String raw = kimi.chat(List.of(
                KimiChatClient.ChatMessage.system(system),
                KimiChatClient.ChatMessage.user(user)
        ), 0.2, 900);

        return parseKbQa(raw, ctx);
    }

    private List<String> expandQueries(String q) {
        String system = "你是搜索词扩写助手。你必须输出严格 JSON（不要 Markdown、不要多余文本）。";
        String user = """
                给定用户搜索词：%s
                输出 JSON：{"queries":["...","...","...","...","..."]}
                规则：
                - queries 最多 5 个
                - 每个 query 2-12 个中文词/短语
                - 避免与原 query 完全重复
                """.formatted(q);
        String raw = kimi.chat(List.of(
                KimiChatClient.ChatMessage.system(system),
                KimiChatClient.ChatMessage.user(user)
        ), 0.2, 300);

        try {
            JsonNode node = objectMapper.readTree(raw != null ? raw.trim() : "{}");
            JsonNode arr = node.get("queries");
            if (arr == null || !arr.isArray()) return List.of();
            List<String> out = new ArrayList<>();
            for (JsonNode x : arr) {
                if (x != null && x.isTextual()) {
                    String s = x.asText();
                    if (StringUtils.hasText(s) && !s.trim().equalsIgnoreCase(q)) out.add(s.trim());
                }
            }
            return out;
        } catch (Exception e) {
            return List.of();
        }
    }

    private void fillAiSnippets(String q, List<SearchResultVO.SearchHit> hits) {
        if (hits == null || hits.isEmpty()) return;
        List<SearchResultVO.SearchHit> need = hits.stream()
                .filter(h -> h != null && (h.getHighlight() == null || h.getHighlight().isBlank()))
                .limit(8)
                .toList();
        if (need.isEmpty()) return;

        String system = "你是搜索结果摘要生成助手。你必须输出严格 JSON（不要 Markdown、不要多余文本）。";
        StringBuilder items = new StringBuilder();
        for (SearchResultVO.SearchHit h : need) {
            items.append("{\"id\":").append(h.getId()).append(",\"title\":")
                    .append(objectMapper.valueToTree(h.getTitle())).append("}\n");
        }
        String user = """
                用户搜索词：%s
                给定若干文档标题，请为每个文档生成一句话摘要（20-60字），并尽量包含与搜索词相关的词。
                输出 JSON：{"snippets":[{"id":1,"highlight":"..."}]}
                其中 highlight 允许包含 <em> 包裹的关键词高亮。

                [items]
                %s
                """.formatted(q, items);

        String raw = kimi.chat(List.of(
                KimiChatClient.ChatMessage.system(system),
                KimiChatClient.ChatMessage.user(user)
        ), 0.3, 500);

        try {
            JsonNode node = objectMapper.readTree(raw != null ? raw.trim() : "{}");
            JsonNode arr = node.get("snippets");
            if (arr == null || !arr.isArray()) return;
            Map<Long, String> map = new HashMap<>();
            for (JsonNode x : arr) {
                if (x == null) continue;
                JsonNode id = x.get("id");
                JsonNode hl = x.get("highlight");
                if (id != null && id.isNumber() && hl != null && hl.isTextual()) {
                    map.put(id.asLong(), hl.asText());
                }
            }
            for (SearchResultVO.SearchHit h : hits) {
                if (h == null || h.getId() == null) continue;
                if (h.getHighlight() == null || h.getHighlight().isBlank()) {
                    String s = map.get(h.getId());
                    if (StringUtils.hasText(s)) h.setHighlight(s);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private String loadDocContentBestEffort(Long docId, Integer status) {
        try {
            // Always check permission by loading doc meta first.
            documentService.getDocumentById(docId);
            if (status != null && status == 1) {
                DocumentContentVO vo = documentService.getPublishedContent(docId);
                return vo != null ? vo.getContent() : null;
            }
            DocumentContentVO vo = documentService.getDraftContent(docId);
            return vo != null ? vo.getContent() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private AiKbQaResponse parseKbQa(String raw, List<DocCtx> ctx) {
        AiKbQaResponse out = new AiKbQaResponse();
        out.setCitations(List.of());
        String s = raw != null ? raw.trim() : "";
        try {
            JsonNode node = objectMapper.readTree(s);
            JsonNode a = node.get("answer");
            out.setAnswer(a != null && a.isTextual() ? a.asText() : s);

            JsonNode cs = node.get("citations");
            if (cs != null && cs.isArray()) {
                List<AiKbQaResponse.Citation> list = new ArrayList<>();
                for (JsonNode c : cs) {
                    if (c == null) continue;
                    JsonNode id = c.get("docId");
                    JsonNode quote = c.get("quote");
                    JsonNode title = c.get("title");
                    if (id == null || !id.isNumber() || quote == null || !quote.isTextual()) continue;
                    AiKbQaResponse.Citation ci = new AiKbQaResponse.Citation();
                    ci.setDocId(id.asLong());
                    ci.setQuote(quote.asText());
                    if (title != null && title.isTextual()) {
                        ci.setTitle(title.asText());
                    } else {
                        // fill from ctx if available
                        for (DocCtx d : ctx) {
                            if (Objects.equals(d.docId, ci.getDocId())) {
                                ci.setTitle(d.title);
                                break;
                            }
                        }
                    }
                    list.add(ci);
                }
                out.setCitations(list);
            }
            return out;
        } catch (Exception e) {
            out.setAnswer(s);
            return out;
        }
    }

    private Access computeAccess(Long currentUserId) {
        List<TeamMember> memberships = teamMemberMapper.selectList(
                new LambdaQueryWrapper<TeamMember>().eq(TeamMember::getUserId, currentUserId)
        );
        List<Long> accessibleTeamIds = memberships.stream().map(TeamMember::getTeamId).toList();
        Map<Long, TeamMember> membershipMap = memberships.stream()
                .collect(Collectors.toMap(TeamMember::getTeamId, m -> m));

        List<Long> accessibleKbIds = accessibleTeamIds.isEmpty() ? List.of() :
                kbMapper.selectList(new LambdaQueryWrapper<KnowledgeBase>()
                                .in(KnowledgeBase::getTeamId, accessibleTeamIds)
                                .eq(KnowledgeBase::getDeleted, 0))
                        .stream()
                        .filter(kb -> {
                            TeamMember m = membershipMap.get(kb.getTeamId());
                            if (m == null) return false;
                            if (kb.isTeamVisible()) return true;
                            return kb.getCreatedBy() != null &&
                                    (kb.getCreatedBy().equals(currentUserId) || m.isAdmin());
                        })
                        .map(KnowledgeBase::getId)
                        .toList();

        return new Access(accessibleTeamIds, accessibleKbIds);
    }

    private static String trimTo(String s, int max) {
        if (s == null) return null;
        if (s.length() <= max) return s;
        return s.substring(0, max);
    }

    private record Access(List<Long> accessibleTeamIds, List<Long> accessibleKbIds) {}

    private record DocCtx(Long docId, String title, String content) {}
}

