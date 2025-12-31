package com.akasha.service;

public interface SearchAdminService {

    /**
     * Rebuild (bulk) search index from current DB/MinIO state.
     * Admin-only.
     */
    com.akasha.search.service.DocSearchService.BulkIndexResult reindexAll();
}
