package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.AdminSetAdminDTO;
import com.akasha.dto.AdminUpdateUserStatusDTO;
import com.akasha.entity.SysUser;
import com.akasha.mapper.SysUserMapper;
import com.akasha.service.AdminService;
import com.akasha.vo.AdminUserVO;
import com.akasha.vo.PageVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final SysUserMapper userMapper;

    @Override
    public PageVO<AdminUserVO> listUsers(long page, long size, String keyword) {
        SecurityUtils.requireAdmin();

        long safePage = Math.max(1, page);
        long safeSize = Math.min(Math.max(1, size), 200);

        Page<SysUser> p = new Page<>(safePage, safeSize);
        LambdaQueryWrapper<SysUser> query = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getDeleted, 0)
                .orderByDesc(SysUser::getCreatedAt);

        if (keyword != null && !keyword.isBlank()) {
            query.and(q -> q.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getNickname, keyword)
                    .or().like(SysUser::getEmail, keyword));
        }

        Page<SysUser> result = userMapper.selectPage(p, query);

        PageVO<AdminUserVO> vo = new PageVO<>();
        vo.setPage(result.getCurrent());
        vo.setSize(result.getSize());
        vo.setTotal(result.getTotal());
        vo.setRecords(result.getRecords().stream().map(this::toUserVO).toList());
        return vo;
    }

    @Override
    @Transactional
    public void updateUserStatus(Long userId, AdminUpdateUserStatusDTO dto) {
        SecurityUtils.requireAdmin();
        if (userId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "userId不能为空");
        }
        if (userId.equals(SecurityUtils.getCurrentUserId()) && dto.getStatus() != null && dto.getStatus() == 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能禁用自己");
        }

        SysUser user = getUserOrThrow(userId);
        user.setStatus(dto.getStatus());
        userMapper.updateById(user);
    }

    @Override
    @Transactional
    public void setUserAdmin(Long userId, AdminSetAdminDTO dto) {
        SecurityUtils.requireAdmin();
        if (userId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "userId不能为空");
        }
        if (userId.equals(SecurityUtils.getCurrentUserId()) && dto.getAdmin() != null && !dto.getAdmin()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能取消自己的管理员权限");
        }

        SysUser user = getUserOrThrow(userId);
        user.setIsAdmin(dto.getAdmin() != null && dto.getAdmin() ? 1 : 0);
        userMapper.updateById(user);
    }

    @Override
    @Transactional
    public void deleteUser(Long userId) {
        SecurityUtils.requireAdmin();
        if (userId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "userId不能为空");
        }
        if (userId.equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能删除自己");
        }

        SysUser user = getUserOrThrow(userId);
        user.setDeleted(1);
        userMapper.updateById(user);
    }

    private SysUser getUserOrThrow(Long userId) {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getId, userId)
                        .eq(SysUser::getDeleted, 0)
        );
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return user;
    }

    private AdminUserVO toUserVO(SysUser user) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setAdmin(user.isAdmin());
        vo.setStatus(user.getStatus());
        vo.setCreatedAt(user.getCreatedAt());
        vo.setUpdatedAt(user.getUpdatedAt());
        return vo;
    }
}
