package com.akasha.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AddDocPermissionDTO {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "权限不能为空")
    @Min(value = 1, message = "权限值无效")
    @Max(value = 3, message = "权限值无效")
    private Integer permission;
}
