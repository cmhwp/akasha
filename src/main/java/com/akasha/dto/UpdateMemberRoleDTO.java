package com.akasha.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UpdateMemberRoleDTO {

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "admin|member|guest", message = "角色必须是 admin/member/guest 之一")
    private String role;
}
