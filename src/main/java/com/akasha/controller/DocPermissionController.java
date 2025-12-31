package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.AddDocPermissionDTO;
import com.akasha.service.DocPermissionService;
import com.akasha.vo.DocPermissionVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class DocPermissionController {

    private final DocPermissionService permissionService;

    @GetMapping("/api/docs/{docId}/permissions")
    public Result<List<DocPermissionVO>> getPermissions(@PathVariable Long docId) {
        List<DocPermissionVO> permissions = permissionService.getDocPermissions(docId);
        return Result.success(permissions);
    }

    @PostMapping("/api/docs/{docId}/permissions")
    public Result<DocPermissionVO> addPermission(@PathVariable Long docId,
                                                  @Valid @RequestBody AddDocPermissionDTO dto) {
        DocPermissionVO vo = permissionService.addPermission(docId, dto);
        return Result.success(vo);
    }

    @PutMapping("/api/docs/permissions/{permissionId}")
    public Result<DocPermissionVO> updatePermission(@PathVariable Long permissionId,
                                                     @RequestParam Integer permission) {
        DocPermissionVO vo = permissionService.updatePermission(permissionId, permission);
        return Result.success(vo);
    }

    @DeleteMapping("/api/docs/permissions/{permissionId}")
    public Result<Void> removePermission(@PathVariable Long permissionId) {
        permissionService.removePermission(permissionId);
        return Result.success();
    }
}
