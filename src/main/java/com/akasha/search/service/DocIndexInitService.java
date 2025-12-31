package com.akasha.search.service;

import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.SysUser;
import com.akasha.entity.Team;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMapper;
import com.akasha.search.entity.DocIndex;
import com.akasha.service.MinioService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocIndexInitService {

    private final DocSearchService searchService;
    private final DocumentMapper documentMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMapper teamMapper;
    private final SysUserMapper userMapper;
    private final MinioService minioService;

    /**
     * Reindex all documents (for initial setup or full rebuild)
     */
    public void reindexAll() {
        log.info("Starting full document reindex...");

        // Get all non-deleted documents
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getDeleted, 0)
        );

        if (docs.isEmpty()) {
            log.info("No documents to index");
            return;
        }

        // Get all knowledge bases
        List<Long> kbIds = docs.stream()
                .map(Document::getKbId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, KnowledgeBase> kbMap = kbMapper.selectBatchIds(kbIds).stream()
                .collect(Collectors.toMap(KnowledgeBase::getId, kb -> kb));

        // Get all teams
        List<Long> teamIds = kbMap.values().stream()
                .map(KnowledgeBase::getTeamId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Team> teamMap = teamMapper.selectBatchIds(teamIds).stream()
                .collect(Collectors.toMap(Team::getId, t -> t));

        // Get all creators
        List<Long> userIds = docs.stream()
                .map(Document::getCreatedBy)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, SysUser> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u));

        // Build index documents
        List<DocIndex> indexDocs = new ArrayList<>();
        for (Document doc : docs) {
            try {
                KnowledgeBase kb = kbMap.get(doc.getKbId());
                Team team = kb != null ? teamMap.get(kb.getTeamId()) : null;
                SysUser creator = userMap.get(doc.getCreatedBy());

                // Get content
                String content = "";
                if (doc.getPublishedContentKey() != null) {
                    content = minioService.getContent(doc.getPublishedContentKey());
                } else if (doc.getDraftContentKey() != null) {
                    content = minioService.getContent(doc.getDraftContentKey());
                }

                DocIndex docIndex = DocIndex.builder()
                        .id(doc.getId())
                        .kbId(doc.getKbId())
                        .kbName(kb != null ? kb.getName() : null)
                        .teamId(kb != null ? kb.getTeamId() : null)
                        .teamName(team != null ? team.getName() : null)
                        .title(doc.getTitle())
                        .content(content)
                        .status(doc.getStatus())
                        .createdBy(doc.getCreatedBy())
                        .creatorName(creator != null ?
                                (creator.getNickname() != null ? creator.getNickname() : creator.getUsername()) : null)
                        .createdAt(doc.getCreatedAt())
                        .publishedAt(doc.getPublishedAt())
                        .wordCount(doc.getWordCount())
                        .build();

                indexDocs.add(docIndex);
            } catch (Exception e) {
                log.error("Failed to prepare document {} for indexing: {}", doc.getId(), e.getMessage());
            }
        }

        // Bulk index
        searchService.bulkIndex(indexDocs);

        log.info("Completed reindex of {} documents", indexDocs.size());
    }

    /**
     * Reindex documents for a specific knowledge base
     */
    public void reindexByKb(Long kbId) {
        log.info("Reindexing documents for KB: {}", kbId);

        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getKbId, kbId)
                        .eq(Document::getDeleted, 0)
        );

        KnowledgeBase kb = kbMapper.selectById(kbId);
        Team team = kb != null ? teamMapper.selectById(kb.getTeamId()) : null;

        List<DocIndex> indexDocs = new ArrayList<>();
        for (Document doc : docs) {
            try {
                SysUser creator = userMapper.selectById(doc.getCreatedBy());

                String content = "";
                if (doc.getPublishedContentKey() != null) {
                    content = minioService.getContent(doc.getPublishedContentKey());
                } else if (doc.getDraftContentKey() != null) {
                    content = minioService.getContent(doc.getDraftContentKey());
                }

                DocIndex docIndex = DocIndex.builder()
                        .id(doc.getId())
                        .kbId(doc.getKbId())
                        .kbName(kb != null ? kb.getName() : null)
                        .teamId(kb != null ? kb.getTeamId() : null)
                        .teamName(team != null ? team.getName() : null)
                        .title(doc.getTitle())
                        .content(content)
                        .status(doc.getStatus())
                        .createdBy(doc.getCreatedBy())
                        .creatorName(creator != null ?
                                (creator.getNickname() != null ? creator.getNickname() : creator.getUsername()) : null)
                        .createdAt(doc.getCreatedAt())
                        .publishedAt(doc.getPublishedAt())
                        .wordCount(doc.getWordCount())
                        .build();

                indexDocs.add(docIndex);
            } catch (Exception e) {
                log.error("Failed to prepare document {} for indexing: {}", doc.getId(), e.getMessage());
            }
        }

        searchService.bulkIndex(indexDocs);
        log.info("Completed reindex of {} documents for KB {}", indexDocs.size(), kbId);
    }
}
