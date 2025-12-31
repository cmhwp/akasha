package com.akasha.websocket.service;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.entity.Document;
import com.akasha.mapper.DocumentMapper;
import com.akasha.service.MinioService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollabDraftSaveService {

    private final DocumentMapper documentMapper;
    private final MinioService minioService;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "collab-draft-saver");
        t.setDaemon(true);
        return t;
    });

    private final ConcurrentHashMap<Long, PendingSave> pending = new ConcurrentHashMap<>();

    /**
     * Debounced server-side save for WS collaboration.
     * This prevents multi-client optimistic-lock conflicts by persisting on the server.
     */
    public void submit(Long docId, Long userId, String content) {
        submit(docId, userId, content, null);
    }

    public void submit(Long docId, Long userId, String content, Integer version) {
        if (docId == null || userId == null) return;

        pending.compute(docId, (id, old) -> {
            PendingSave p = old != null ? old : new PendingSave();
            p.docId = docId;
            p.userId = userId;
            p.content = content != null ? content : "";
            p.version = version;

            if (p.future != null) {
                p.future.cancel(false);
            }
            p.future = scheduler.schedule(() -> {
                try {
                    doSave(p.docId);
                } catch (Exception e) {
                    log.warn("Collab draft save failed, docId={}, reason={}", p.docId, e.getMessage());
                }
            }, 1200, TimeUnit.MILLISECONDS);
            return p;
        });
    }

    private void doSave(Long docId) {
        PendingSave p = pending.get(docId);
        if (p == null) return;

        String content = p.content != null ? p.content : "";
        Long userId = p.userId;
        log.debug("Collab draft saving: docId={}, userId={}, len={}", docId, userId, content.length());

        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }

        String contentKey = doc.getDraftContentKey();
        if (contentKey == null || contentKey.isBlank()) {
            contentKey = "docs/" + UUID.randomUUID() + "/draft.md";
        }

        minioService.uploadContent(content, contentKey);

        LocalDateTime now = LocalDateTime.now();
        Integer targetVersion = p.version;

        LambdaUpdateWrapper<Document> update = new LambdaUpdateWrapper<Document>()
                .eq(Document::getId, docId)
                .eq(Document::getDeleted, 0)
                .set(Document::getDraftContentKey, contentKey)
                .set(Document::getDraftUpdatedAt, now)
                .set(Document::getDraftUpdatedBy, userId)
                .set(Document::getWordCount, content.length());

        // WS patch mode may provide an authoritative version; avoid incrementing twice.
        if (targetVersion != null && targetVersion > 0) {
            update.set(Document::getVersion, targetVersion);
        } else {
            update.setSql("version = version + 1");
        }

        documentMapper.update(null,
                update
        );

        Document updated = documentMapper.selectById(docId);
        Integer version = updated != null ? updated.getVersion() : null;
        log.debug("Collab draft saved: docId={}, version={}", docId, version);
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }

    private static final class PendingSave {
        private Long docId;
        private Long userId;
        private String content;
        private Integer version;
        private ScheduledFuture<?> future;
    }
}
