package com.akasha.service.impl;

import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch.core.CountRequest;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.search.entity.DocIndex;
import com.akasha.vo.SearchStatusVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchStatusServiceImpl implements com.akasha.service.SearchStatusService {

    private final co.elastic.clients.elasticsearch.ElasticsearchClient esClient;

    @Override
    public SearchStatusVO status() {
        SecurityUtils.requireAdmin();

        SearchStatusVO vo = new SearchStatusVO();
        vo.setIndexName(DocIndex.INDEX_NAME);

        try {
            boolean exists = esClient.indices().exists(ExistsRequest.of(e -> e.index(DocIndex.INDEX_NAME))).value();
            vo.setIndexExists(exists);
            vo.setEsReachable(true);
            if (exists) {
                long count = esClient.count(CountRequest.of(c -> c.index(DocIndex.INDEX_NAME))).count();
                vo.setDocCount(count);
            } else {
                vo.setDocCount(0);
            }
        } catch (ElasticsearchException ex) {
            log.warn("Search status: ES exception: {}", ex.getMessage());
            vo.setEsReachable(false);
            vo.setIndexExists(false);
            vo.setDocCount(0);
        } catch (Exception ex) {
            log.warn("Search status: error: {}", ex.getMessage());
            vo.setEsReachable(false);
            vo.setIndexExists(false);
            vo.setDocCount(0);
        }
        return vo;
    }
}

