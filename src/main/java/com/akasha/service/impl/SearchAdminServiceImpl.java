package com.akasha.service.impl;

import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.SysUser;
import com.akasha.entity.Team;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMapper;
import com.akasha.search.entity.DocIndex;
import com.akasha.search.service.DocSearchService;
import com.akasha.service.MinioService;
import com.akasha.service.SearchAdminService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchAdminServiceImpl implements SearchAdminService {

    private final DocSearchService searchService;
    private final DocumentMapper documentMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMapper teamMapper;
    private final SysUserMapper userMapper;
    private final MinioService minioService;

    @Override
    @Transactional(readOnly = true)
    public com.akasha.search.service.DocSearchService.BulkIndexResult reindexAll() {
        SecurityUtils.requireAdmin();

        // Ensure index exists (will fallback to standard analyzer if IK is missing).
        try {
            searchService.createIndexIfNotExists();
        } catch (Exception e) {
            log.warn("Reindex: create index failed: {}", e.getMessage());
        }

        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getDeleted, 0)
                        .orderByAsc(Document::getId)
        );
        if (docs.isEmpty()) {
            return com.akasha.search.service.DocSearchService.BulkIndexResult.empty();
        }

        Map<Long, KnowledgeBase> kbMap = new HashMap<>();
        Map<Long, Team> teamMap = new HashMap<>();
        Map<Long, SysUser> userMap = new HashMap<>();

        for (Document d : docs) {
            if (d.getKbId() != null) {
                kbMap.computeIfAbsent(d.getKbId(), kbMapper::selectById);
            }
            if (d.getCreatedBy() != null) {
                userMap.computeIfAbsent(d.getCreatedBy(), userMapper::selectById);
            }
        }
        for (KnowledgeBase kb : kbMap.values()) {
            if (kb != null && kb.getTeamId() != null) {
                teamMap.computeIfAbsent(kb.getTeamId(), teamMapper::selectById);
            }
        }

        List<DocIndex> indices = docs.stream().map(d -> {
            KnowledgeBase kb = d.getKbId() != null ? kbMap.get(d.getKbId()) : null;
            Team team = kb != null && kb.getTeamId() != null ? teamMap.get(kb.getTeamId()) : null;
            SysUser creator = d.getCreatedBy() != null ? userMap.get(d.getCreatedBy()) : null;

            String content = "";
            try {
                if (d.getPublishedContentKey() != null) {
                    content = minioService.getContent(d.getPublishedContentKey());
                } else if (d.getDraftContentKey() != null) {
                    content = minioService.getContent(d.getDraftContentKey());
                }
            } catch (Exception e) {
                // Keep going; allow indexing even if content missing.
            }

            return DocIndex.builder()
                    .id(d.getId())
                    .kbId(d.getKbId())
                    .kbName(kb != null ? kb.getName() : null)
                    .teamId(kb != null ? kb.getTeamId() : null)
                    .teamName(team != null ? team.getName() : null)
                    .title(d.getTitle())
                    .content(content)
                    .status(d.getStatus())
                    .createdBy(d.getCreatedBy())
                    .creatorName(creator != null ?
                            (creator.getNickname() != null ? creator.getNickname() : creator.getUsername()) : null)
                    .createdAt(d.getCreatedAt())
                    .publishedAt(d.getPublishedAt())
                    .wordCount(d.getWordCount())
                    .build();
        }).toList();

        com.akasha.search.service.DocSearchService.BulkIndexResult result = searchService.bulkIndex(indices);
        log.info("Reindex done: docs={}, ok={}, errors={}", indices.size(), result.ok(), result.errors().size());
        return result;
    }
}
