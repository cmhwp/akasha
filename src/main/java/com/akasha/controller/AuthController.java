package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.ChangePasswordDTO;
import com.akasha.dto.LoginDTO;
import com.akasha.dto.RegisterDTO;
import com.akasha.dto.UpdateProfileDTO;
import com.akasha.service.AuthService;
import com.akasha.vo.LoginVO;
import com.akasha.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        LoginVO loginVO = authService.login(loginDTO);
        return Result.success(loginVO);
    }

    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO registerDTO) {
        UserVO userVO = authService.register(registerDTO);
        return Result.success(userVO);
    }

    @GetMapping("/me")
    public Result<UserVO> getCurrentUser() {
        UserVO userVO = authService.getCurrentUser();
        return Result.success(userVO);
    }

    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileDTO dto) {
        UserVO userVO = authService.updateProfile(dto);
        return Result.success(userVO);
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        authService.changePassword(dto);
        return Result.success();
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        String url = authService.uploadAvatar(file);
        return Result.success(url);
    }
}
