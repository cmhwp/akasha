package com.akasha.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.Refresh;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import com.akasha.dto.SearchDTO;
import com.akasha.search.entity.DocIndex;
import com.akasha.vo.SearchResultVO;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocSearchService {

    private final ElasticsearchClient esClient;

    @PostConstruct
    public void init() {
        try {
            createIndexIfNotExists();
        } catch (Exception e) {
            log.warn("Failed to initialize Elasticsearch index: {}", e.getMessage());
        }
    }

    /**
     * Create index with mappings if not exists
     */
    public void createIndexIfNotExists() throws IOException {
        boolean exists = esClient.indices()
                .exists(ExistsRequest.of(e -> e.index(DocIndex.INDEX_NAME)))
                .value();

        if (!exists) {
            try {
                // Prefer IK analyzer if installed; fallback to standard analyzer for out-of-box ES.
                esClient.indices().create(buildCreateIndexRequest("ik_max_word", "ik_smart"));
                log.info("Created Elasticsearch index: {} (ik)", DocIndex.INDEX_NAME);
            } catch (Exception e) {
                log.warn("Create index with IK failed, fallback to standard analyzer: {}", e.getMessage());
                esClient.indices().create(buildCreateIndexRequest("standard", "standard"));
                log.info("Created Elasticsearch index: {} (standard)", DocIndex.INDEX_NAME);
            }
        }
    }

    private CreateIndexRequest buildCreateIndexRequest(String analyzer, String searchAnalyzer) {
        return CreateIndexRequest.of(c -> c
                .index(DocIndex.INDEX_NAME)
                .mappings(m -> m
                        .properties("id", p -> p.long_(l -> l))
                        .properties("kbId", p -> p.long_(l -> l))
                        .properties("kbName", p -> p.keyword(k -> k))
                        .properties("teamId", p -> p.long_(l -> l))
                        .properties("teamName", p -> p.keyword(k -> k))
                        .properties("title", p -> p.text(t -> t
                                .analyzer(analyzer)
                                .searchAnalyzer(searchAnalyzer)
                                .fields("keyword", f -> f.keyword(k -> k))))
                        .properties("content", p -> p.text(t -> t
                                .analyzer(analyzer)
                                .searchAnalyzer(searchAnalyzer)))
                        .properties("status", p -> p.integer(i -> i))
                        .properties("createdBy", p -> p.long_(l -> l))
                        .properties("creatorName", p -> p.keyword(k -> k))
                        .properties("createdAt", p -> p.date(d -> d))
                        .properties("publishedAt", p -> p.date(d -> d))
                        .properties("wordCount", p -> p.integer(i -> i))
                )
                .settings(s -> s
                        .numberOfShards("1")
                        .numberOfReplicas("0")
                )
        );
    }

    /**
     * Index a document
     */
    public void indexDocument(DocIndex doc) {
        try {
            IndexRequest<DocIndex> request = IndexRequest.of(i -> i
                    .index(DocIndex.INDEX_NAME)
                    .id(String.valueOf(doc.getId()))
                    .document(doc)
            );

            esClient.index(request);
            log.debug("Indexed document: {}", doc.getId());
        } catch (Exception e) {
            log.error("Failed to index document {}: {}", doc.getId(), e.getMessage());
        }
    }

    /**
     * Update a document
     */
    public void updateDocument(DocIndex doc) {
        try {
            UpdateRequest<DocIndex, DocIndex> request = UpdateRequest.of(u -> u
                    .index(DocIndex.INDEX_NAME)
                    .id(String.valueOf(doc.getId()))
                    .doc(doc)
                    .docAsUpsert(true)
            );

            esClient.update(request, DocIndex.class);
            log.debug("Updated document in index: {}", doc.getId());
        } catch (Exception e) {
            log.error("Failed to update document {}: {}", doc.getId(), e.getMessage());
        }
    }

    /**
     * Delete a document from index
     */
    public void deleteDocument(Long docId) {
        try {
            DeleteRequest request = DeleteRequest.of(d -> d
                    .index(DocIndex.INDEX_NAME)
                    .id(String.valueOf(docId))
            );

            esClient.delete(request);
            log.debug("Deleted document from index: {}", docId);
        } catch (Exception e) {
            log.error("Failed to delete document {}: {}", docId, e.getMessage());
        }
    }

    /**
     * Search documents
     */
    public SearchResultVO search(SearchDTO dto, List<Long> accessibleKbIds) {
        try {
            // Build query
            BoolQuery.Builder boolQuery = new BoolQuery.Builder();

            // Keyword search
            if (dto.getKeyword() != null && !dto.getKeyword().trim().isEmpty()) {
                boolQuery.must(Query.of(q -> q
                        .multiMatch(m -> m
                                .query(dto.getKeyword())
                                .fields("title^3", "content")
                        )
                ));
            }

            // KB filter (security: only search in accessible KBs)
            if (accessibleKbIds == null || accessibleKbIds.isEmpty()) {
                return SearchResultVO.builder().total(0L).hits(new ArrayList<>()).build();
            }
            List<String> kbIdStrings = accessibleKbIds.stream()
                    .map(String::valueOf)
                    .toList();
            boolQuery.filter(Query.of(q -> q
                    .terms(t -> t
                            .field("kbId")
                            .terms(v -> v.value(kbIdStrings.stream()
                                    .map(co.elastic.clients.elasticsearch._types.FieldValue::of)
                                    .toList()))
                    )
            ));

            // KB filter
            if (dto.getKbId() != null) {
                boolQuery.filter(Query.of(q -> q
                        .term(t -> t.field("kbId").value(dto.getKbId()))
                ));
            }

            // Team filter (specific)
            if (dto.getTeamId() != null) {
                boolQuery.filter(Query.of(q -> q
                        .term(t -> t.field("teamId").value(dto.getTeamId()))
                ));
            }

            // Status filter
            if (dto.getStatus() != null) {
                boolQuery.filter(Query.of(q -> q
                        .term(t -> t.field("status").value(dto.getStatus()))
                ));
            }

            // Execute search
            SearchRequest request = SearchRequest.of(s -> s
                    .index(DocIndex.INDEX_NAME)
                    .query(Query.of(q -> q.bool(boolQuery.build())))
                    .from(dto.getFrom())
                    .size(dto.getSizeOrDefault())
                    .highlight(h -> h
                            .fields("title", HighlightField.of(f -> f
                                    .preTags("<em>")
                                    .postTags("</em>")))
                            .fields("content", HighlightField.of(f -> f
                                    .preTags("<em>")
                                    .postTags("</em>")
                                    .fragmentSize(200)
                                    .numberOfFragments(3)))
                    )
            );

            SearchResponse<DocIndex> response = esClient.search(request, DocIndex.class);

            // Build result
            List<SearchResultVO.SearchHit> hits = new ArrayList<>();
            for (Hit<DocIndex> hit : response.hits().hits()) {
                DocIndex doc = hit.source();
                if (doc == null) continue;

                String highlight = "";
                Map<String, List<String>> highlightFields = hit.highlight();
                if (highlightFields != null) {
                    if (highlightFields.containsKey("content")) {
                        highlight = String.join("...", highlightFields.get("content"));
                    } else if (highlightFields.containsKey("title")) {
                        highlight = String.join("", highlightFields.get("title"));
                    }
                }

                hits.add(SearchResultVO.SearchHit.builder()
                        .id(doc.getId())
                        .kbId(doc.getKbId())
                        .kbName(doc.getKbName())
                        .teamId(doc.getTeamId())
                        .teamName(doc.getTeamName())
                        .title(doc.getTitle())
                        .highlight(highlight)
                        .status(doc.getStatus())
                        .creatorName(doc.getCreatorName())
                        .createdAt(doc.getCreatedAt())
                        .publishedAt(doc.getPublishedAt())
                        .score(hit.score())
                        .build());
            }

            long total = response.hits().total() != null ? response.hits().total().value() : 0;

            return SearchResultVO.builder()
                    .total(total)
                    .hits(hits)
                    .build();

        } catch (Exception e) {
            log.error("Search failed: {}", e.getMessage());
            return SearchResultVO.builder()
                    .total(0L)
                    .hits(new ArrayList<>())
                    .build();
        }
    }

    /**
     * Bulk index documents
     */
    public BulkIndexResult bulkIndex(List<DocIndex> docs) {
        if (docs == null || docs.isEmpty()) {
            return BulkIndexResult.empty();
        }

        try {
            BulkRequest.Builder br = new BulkRequest.Builder();
            // Ensure caller can query count immediately after reindex.
            br.refresh(Refresh.WaitFor);

            for (DocIndex doc : docs) {
                br.operations(op -> op
                        .index(idx -> idx
                                .index(DocIndex.INDEX_NAME)
                                .id(String.valueOf(doc.getId()))
                                .document(doc)
                        )
                );
            }

            BulkResponse result = esClient.bulk(br.build());

            if (result.errors()) {
                List<String> errors = result.items().stream()
                        .filter(i -> i != null && i.error() != null)
                        .map(i -> {
                            String reason = i.error().reason();
                            return reason != null ? reason : String.valueOf(i.error());
                        })
                        .limit(5)
                        .collect(Collectors.toList());
                log.error("Bulk indexing had errors, sample={}", errors);
                return BulkIndexResult.failure(docs.size(), errors);
            } else {
                log.info("Bulk indexed {} documents", docs.size());
                return BulkIndexResult.success(docs.size());
            }
        } catch (Exception e) {
            log.error("Bulk index failed: {}", e.getMessage());
            return BulkIndexResult.failure(docs.size(), List.of(e.getMessage()));
        }
    }

    public record BulkIndexResult(boolean ok, int attempted, List<String> errors) {
        public static BulkIndexResult empty() {
            return new BulkIndexResult(true, 0, List.of());
        }

        public static BulkIndexResult success(int attempted) {
            return new BulkIndexResult(true, attempted, List.of());
        }

        public static BulkIndexResult failure(int attempted, List<String> errors) {
            return new BulkIndexResult(false, attempted, errors != null ? errors : List.of());
        }
    }
}
