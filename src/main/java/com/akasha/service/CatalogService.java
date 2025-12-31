package com.akasha.service;

import com.akasha.dto.CreateCatalogDTO;
import com.akasha.dto.MoveCatalogDTO;
import com.akasha.dto.UpdateCatalogDTO;
import com.akasha.vo.CatalogVO;

import java.util.List;

public interface CatalogService {

    List<CatalogVO> getCatalogTree(Long kbId);

    CatalogVO createCatalog(Long kbId, CreateCatalogDTO dto);

    CatalogVO updateCatalog(Long catalogId, UpdateCatalogDTO dto);

    void deleteCatalog(Long catalogId);

    CatalogVO moveCatalog(Long catalogId, MoveCatalogDTO dto);

    void batchSort(Long kbId, List<Long> catalogIds);
}
