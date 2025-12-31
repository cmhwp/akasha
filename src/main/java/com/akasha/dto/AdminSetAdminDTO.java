package com.akasha.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminSetAdminDTO {

    @NotNull(message = "admin不能为空")
    private Boolean admin;
}

