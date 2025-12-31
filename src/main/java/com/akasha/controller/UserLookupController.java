package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.SysUser;
import com.akasha.mapper.SysUserMapper;
import com.akasha.vo.UserBasicVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserLookupController {

    private final SysUserMapper userMapper;

    /**
     * Resolve a username to a user basic profile.
     * Used by invite flows to avoid requiring the inviter to know userId.
     */
    @GetMapping("/resolve")
    public Result<UserBasicVO> resolve(@RequestParam String username) {
        // Ensure authenticated
        SecurityUtils.getCurrentUserId();

        String u = username != null ? username.trim() : "";
        if (!StringUtils.hasText(u)) {
            return Result.success(null);
        }

        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, u)
                        .eq(SysUser::getDeleted, 0)
                        .eq(SysUser::getStatus, 1)
        );
        if (user == null) {
            return Result.success(null);
        }
        return Result.success(toBasic(user));
    }

    /**
     * Search users by username/nickname. Returns a small list for autocomplete.
     */
    @GetMapping("/search")
    public Result<List<UserBasicVO>> search(@RequestParam(required = false) String keyword) {
        // Ensure authenticated
        SecurityUtils.getCurrentUserId();

        String k = keyword != null ? keyword.trim() : "";
        if (!StringUtils.hasText(k) || k.length() < 2) {
            return Result.success(List.of());
        }

        List<SysUser> users = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getDeleted, 0)
                        .eq(SysUser::getStatus, 1)
                        .and(w -> w.like(SysUser::getUsername, k).or().like(SysUser::getNickname, k))
                        .last("LIMIT 10")
        );
        return Result.success(users.stream().map(UserLookupController::toBasic).collect(Collectors.toList()));
    }

    private static UserBasicVO toBasic(SysUser user) {
        UserBasicVO vo = new UserBasicVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        return vo;
    }
}
