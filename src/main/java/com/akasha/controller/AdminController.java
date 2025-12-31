package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.AdminSetAdminDTO;
import com.akasha.dto.AdminUpdateUserStatusDTO;
import com.akasha.service.AdminService;
import com.akasha.vo.AdminUserVO;
import com.akasha.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    public Result<PageVO<AdminUserVO>> listUsers(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "20") long size,
                                                @RequestParam(required = false) String keyword) {
        return Result.success(adminService.listUsers(page, size, keyword));
    }

    @PutMapping("/users/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable("id") Long userId,
                                         @Valid @RequestBody AdminUpdateUserStatusDTO dto) {
        adminService.updateUserStatus(userId, dto);
        return Result.success();
    }

    @PutMapping("/users/{id}/admin")
    public Result<Void> setUserAdmin(@PathVariable("id") Long userId,
                                     @Valid @RequestBody AdminSetAdminDTO dto) {
        adminService.setUserAdmin(userId, dto);
        return Result.success();
    }

    @DeleteMapping("/users/{id}")
    public Result<Void> deleteUser(@PathVariable("id") Long userId) {
        adminService.deleteUser(userId);
        return Result.success();
    }
}

