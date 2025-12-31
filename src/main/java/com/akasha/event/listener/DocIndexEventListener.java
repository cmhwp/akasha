package com.akasha.event.listener;

import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.SysUser;
import com.akasha.entity.Team;
import com.akasha.event.DocDeleteEvent;
import com.akasha.event.DocPublishEvent;
import com.akasha.event.DocUpdateEvent;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMapper;
import com.akasha.search.entity.DocIndex;
import com.akasha.search.service.DocSearchService;
import com.akasha.service.MinioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DocIndexEventListener {

    private final DocSearchService searchService;
    private final DocumentMapper documentMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMapper teamMapper;
    private final SysUserMapper userMapper;
    private final MinioService minioService;

    @Async("searchIndexExecutor")
    @EventListener
    public void handleDocPublish(DocPublishEvent event) {
        log.info("Handling doc publish event for doc: {}", event.getDocId());
        indexDocument(event.getDocId());
    }

    @Async("searchIndexExecutor")
    @EventListener
    public void handleDocUpdate(DocUpdateEvent event) {
        log.info("Handling doc update event for doc: {}", event.getDocId());
        indexDocument(event.getDocId());
    }

    @Async("searchIndexExecutor")
    @EventListener
    public void handleDocDelete(DocDeleteEvent event) {
        log.info("Handling doc delete event for doc: {}", event.getDocId());
        searchService.deleteDocument(event.getDocId());
    }

    private void indexDocument(Long docId) {
        try {
            Document doc = documentMapper.selectById(docId);
            if (doc == null || doc.getDeleted() == 1) {
                searchService.deleteDocument(docId);
                return;
            }

            KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
            Team team = kb != null ? teamMapper.selectById(kb.getTeamId()) : null;
            SysUser creator = userMapper.selectById(doc.getCreatedBy());

            // Get content from MinIO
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

            searchService.indexDocument(docIndex);
        } catch (Exception e) {
            log.error("Failed to index document {}: {}", docId, e.getMessage());
        }
    }
}
