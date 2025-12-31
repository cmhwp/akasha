package com.akasha.service;

import com.akasha.dto.AdminSetAdminDTO;
import com.akasha.dto.AdminUpdateUserStatusDTO;
import com.akasha.vo.AdminUserVO;
import com.akasha.vo.PageVO;

public interface AdminService {

    PageVO<AdminUserVO> listUsers(long page, long size, String keyword);

    void updateUserStatus(Long userId, AdminUpdateUserStatusDTO dto);

    void setUserAdmin(Long userId, AdminSetAdminDTO dto);

    void deleteUser(Long userId);
}

