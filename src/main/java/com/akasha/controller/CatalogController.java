package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.CreateCatalogDTO;
import com.akasha.dto.MoveCatalogDTO;
import com.akasha.dto.UpdateCatalogDTO;
import com.akasha.service.CatalogService;
import com.akasha.vo.CatalogVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    @GetMapping("/api/kbs/{kbId}/catalog")
    public Result<List<CatalogVO>> getCatalogTree(@PathVariable Long kbId) {
        List<CatalogVO> tree = catalogService.getCatalogTree(kbId);
        return Result.success(tree);
    }

    @PostMapping("/api/kbs/{kbId}/catalog")
    public Result<CatalogVO> createCatalog(@PathVariable Long kbId,
                                            @Valid @RequestBody CreateCatalogDTO dto) {
        CatalogVO vo = catalogService.createCatalog(kbId, dto);
        return Result.success(vo);
    }

    @PutMapping("/api/catalog/{id}")
    public Result<CatalogVO> updateCatalog(@PathVariable Long id,
                                            @Valid @RequestBody UpdateCatalogDTO dto) {
        CatalogVO vo = catalogService.updateCatalog(id, dto);
        return Result.success(vo);
    }

    @DeleteMapping("/api/catalog/{id}")
    public Result<Void> deleteCatalog(@PathVariable Long id) {
        catalogService.deleteCatalog(id);
        return Result.success();
    }

    @PutMapping("/api/catalog/{id}/move")
    public Result<CatalogVO> moveCatalog(@PathVariable Long id,
                                          @Valid @RequestBody MoveCatalogDTO dto) {
        CatalogVO vo = catalogService.moveCatalog(id, dto);
        return Result.success(vo);
    }

    @PutMapping("/api/kbs/{kbId}/catalog/sort")
    public Result<Void> batchSort(@PathVariable Long kbId,
                                   @RequestBody List<Long> catalogIds) {
        catalogService.batchSort(kbId, catalogIds);
        return Result.success();
    }
}
