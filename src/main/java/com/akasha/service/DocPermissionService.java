package com.akasha.service;

import com.akasha.dto.AddDocPermissionDTO;
import com.akasha.vo.DocPermissionVO;

import java.util.List;

public interface DocPermissionService {

    List<DocPermissionVO> getDocPermissions(Long docId);

    DocPermissionVO addPermission(Long docId, AddDocPermissionDTO dto);

    DocPermissionVO updatePermission(Long permissionId, Integer permission);

    void removePermission(Long permissionId);
}
