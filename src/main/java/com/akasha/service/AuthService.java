package com.akasha.service;

import com.akasha.dto.ChangePasswordDTO;
import com.akasha.dto.LoginDTO;
import com.akasha.dto.RegisterDTO;
import com.akasha.dto.UpdateProfileDTO;
import com.akasha.vo.LoginVO;
import com.akasha.vo.UserVO;
import org.springframework.web.multipart.MultipartFile;

public interface AuthService {

    LoginVO login(LoginDTO loginDTO);

    UserVO register(RegisterDTO registerDTO);

    UserVO getCurrentUser();

    UserVO updateProfile(UpdateProfileDTO dto);

    void changePassword(ChangePasswordDTO dto);

    String uploadAvatar(MultipartFile file);
}
