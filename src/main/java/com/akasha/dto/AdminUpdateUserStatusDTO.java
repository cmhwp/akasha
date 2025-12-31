package com.akasha.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminUpdateUserStatusDTO {

    @NotNull(message = "status不能为空")
    @Min(value = 0, message = "status只能是0或1")
    @Max(value = 1, message = "status只能是0或1")
    private Integer status;
}

