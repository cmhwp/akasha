package com.akasha.websocket.service;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.entity.Document;
import com.akasha.mapper.DocumentMapper;
import com.akasha.service.MinioService;
import com.akasha.websocket.dto.CollabMessage;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollabOtService {

    private final DocumentMapper documentMapper;
    private final MinioService minioService;

    private final ConcurrentHashMap<Long, DocState> states = new ConcurrentHashMap<>();

    public DocState getOrInit(Long docId) {
        if (docId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "docId不能为空");
        }
        return states.computeIfAbsent(docId, this::loadState);
    }

    private DocState loadState(Long docId) {
        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }
        String content = "";
        if (doc.getDraftContentKey() != null) {
            content = minioService.getContent(doc.getDraftContentKey());
        }
        int rev = doc.getVersion() != null ? doc.getVersion() : 1;
        return new DocState(docId, content, rev);
    }

    public ApplyResult applyOp(Long docId,
                              int baseRevision,
                              List<CollabMessage.TextOpComponent> incomingOps,
                              String clientId) {
        DocState state = getOrInit(docId);
        synchronized (state.lock) {
            if (baseRevision > state.revision) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "baseRevision非法");
            }
            List<CollabMessage.TextOpComponent> ops = TextOt.normalize(incomingOps);
            if (ops.isEmpty()) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "ops不能为空");
            }

            // Transform against history since baseRevision
            int oldestCovered = state.history.isEmpty() ? state.revision : state.history.peekFirst().revision - 1;
            if (baseRevision < oldestCovered) {
                return ApplyResult.needSync(state.content, state.revision);
            }

            List<CollabMessage.TextOpComponent> transformed = ops;
            for (AppliedOp h : state.history) {
                if (h.revision <= baseRevision) continue;
                transformed = TextOt.transform(transformed, h.ops, clientId, h.clientId);
            }

            String updated = TextOt.apply(state.content, transformed);
            state.content = updated;
            state.revision += 1;
            state.history.addLast(new AppliedOp(state.revision, transformed, clientId));
            while (state.history.size() > 500) {
                state.history.removeFirst();
            }
            return ApplyResult.applied(updated, state.revision, transformed);
        }
    }

    public static final class DocState {
        public final Long docId;
        public volatile String content;
        public volatile int revision;
        public final Object lock = new Object();
        public final Deque<AppliedOp> history = new ArrayDeque<>();

        public DocState(Long docId, String content, int revision) {
            this.docId = docId;
            this.content = content != null ? content : "";
            this.revision = revision;
        }
    }

    private static final class AppliedOp {
        private final int revision;
        private final List<CollabMessage.TextOpComponent> ops;
        private final String clientId;

        private AppliedOp(int revision, List<CollabMessage.TextOpComponent> ops, String clientId) {
            this.revision = revision;
            this.ops = ops;
            this.clientId = clientId;
        }
    }

    public sealed interface ApplyResult {
        record Applied(String content, int revision, List<CollabMessage.TextOpComponent> ops) implements ApplyResult {}
        record NeedSync(String content, int revision) implements ApplyResult {}

        static Applied applied(String content, int revision, List<CollabMessage.TextOpComponent> ops) {
            return new Applied(content, revision, ops);
        }

        static NeedSync needSync(String content, int revision) {
            return new NeedSync(content, revision);
        }
    }
}

