package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.CreateKbDTO;
import com.akasha.dto.UpdateKbDTO;
import com.akasha.service.KnowledgeBaseService;
import com.akasha.vo.KnowledgeBaseVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/kbs")
@RequiredArgsConstructor
public class KnowledgeBaseController {

    private final KnowledgeBaseService kbService;

    @PostMapping
    public Result<KnowledgeBaseVO> createKb(@Valid @RequestBody CreateKbDTO dto) {
        KnowledgeBaseVO vo = kbService.createKb(dto);
        return Result.success(vo);
    }

    @GetMapping("/team/{teamId}")
    public Result<List<KnowledgeBaseVO>> getKbsByTeamId(@PathVariable Long teamId) {
        List<KnowledgeBaseVO> kbs = kbService.getKbsByTeamId(teamId);
        return Result.success(kbs);
    }

    @GetMapping("/{id}")
    public Result<KnowledgeBaseVO> getKbById(@PathVariable Long id) {
        KnowledgeBaseVO vo = kbService.getKbById(id);
        return Result.success(vo);
    }

    @PutMapping("/{id}")
    public Result<KnowledgeBaseVO> updateKb(@PathVariable Long id,
                                             @Valid @RequestBody UpdateKbDTO dto) {
        KnowledgeBaseVO vo = kbService.updateKb(id, dto);
        return Result.success(vo);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteKb(@PathVariable Long id) {
        kbService.deleteKb(id);
        return Result.success();
    }
}
