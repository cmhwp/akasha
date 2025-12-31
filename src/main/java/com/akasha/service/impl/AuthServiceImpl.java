package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.dto.ChangePasswordDTO;
import com.akasha.dto.LoginDTO;
import com.akasha.dto.RegisterDTO;
import com.akasha.dto.UpdateProfileDTO;
import com.akasha.entity.SysUser;
import com.akasha.entity.Team;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMapper;
import com.akasha.mapper.TeamMemberMapper;
import com.akasha.security.UserPrincipal;
import com.akasha.security.jwt.JwtTokenProvider;
import com.akasha.service.AuthService;
import com.akasha.service.MinioService;
import com.akasha.vo.LoginVO;
import com.akasha.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final MinioService minioService;

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginDTO.getUsername(),
                        loginDTO.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String token = tokenProvider.generateToken(userPrincipal.getId(), userPrincipal.getUsername());

        UserVO userVO = new UserVO();
        userVO.setId(userPrincipal.getId());
        userVO.setUsername(userPrincipal.getUsername());
        userVO.setNickname(userPrincipal.getNickname());
        userVO.setEmail(userPrincipal.getEmail());
        userVO.setAvatar(userPrincipal.getAvatar());

        return new LoginVO(token, userVO);
    }

    @Override
    @Transactional
    public UserVO register(RegisterDTO registerDTO) {
        // Check if username exists
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, registerDTO.getUsername())
        );
        if (count > 0) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }

        // Check if email exists
        if (registerDTO.getEmail() != null) {
            Long emailCount = userMapper.selectCount(
                    new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getEmail, registerDTO.getEmail())
            );
            if (emailCount > 0) {
                throw new BusinessException(ResultCode.EMAIL_EXISTS);
            }
        }

        // Create user
        SysUser user = new SysUser();
        user.setUsername(registerDTO.getUsername());
        user.setPassword(passwordEncoder.encode(registerDTO.getPassword()));
        user.setNickname(registerDTO.getNickname() != null ? registerDTO.getNickname() : registerDTO.getUsername());
        user.setEmail(registerDTO.getEmail());
        user.setIsAdmin(0);
        user.setStatus(1);
        user.setDeleted(0);

        userMapper.insert(user);

        // Create personal space (team) for the new user
        Team team = new Team();
        team.setName(user.getUsername() + "的空间");
        team.setDescription("个人空间");
        team.setOwnerId(user.getId());
        team.setDeleted(0);
        teamMapper.insert(team);

        TeamMember member = new TeamMember();
        member.setTeamId(team.getId());
        member.setUserId(user.getId());
        member.setRole(TeamMember.ROLE_OWNER);
        member.setJoinedAt(java.time.LocalDateTime.now());
        teamMemberMapper.insert(member);

        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public UserVO getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        SysUser user = userMapper.selectById(userPrincipal.getId());

        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    @Transactional
    public UserVO updateProfile(UpdateProfileDTO dto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

        SysUser user = userMapper.selectById(userPrincipal.getId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // Update nickname
        if (dto.getNickname() != null) {
            user.setNickname(dto.getNickname());
        }

        // Update email (check uniqueness)
        if (dto.getEmail() != null && !dto.getEmail().equals(user.getEmail())) {
            Long emailCount = userMapper.selectCount(
                    new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getEmail, dto.getEmail())
                            .ne(SysUser::getId, user.getId())
            );
            if (emailCount > 0) {
                throw new BusinessException(ResultCode.EMAIL_EXISTS);
            }
            user.setEmail(dto.getEmail());
        }

        // Update avatar
        if (dto.getAvatar() != null) {
            user.setAvatar(dto.getAvatar());
        }

        userMapper.updateById(user);

        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordDTO dto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

        SysUser user = userMapper.selectById(userPrincipal.getId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // Verify old password
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        // Update password
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(user);
    }

    @Override
    @Transactional
    public String uploadAvatar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "头像文件不能为空");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "头像文件必须是图片");
        }
        long maxSize = 5L * 1024 * 1024;
        if (file.getSize() > maxSize) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "头像文件大小不能超过5MB");
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

        SysUser user = userMapper.selectById(userPrincipal.getId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        String key = minioService.uploadFile(file, "avatars/" + user.getId());
        String url = minioService.getPublicFileUrl(key);

        user.setAvatar(url);
        userMapper.updateById(user);

        return url;
    }
}
