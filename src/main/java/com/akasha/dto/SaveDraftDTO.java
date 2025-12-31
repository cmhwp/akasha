package com.akasha.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SaveDraftDTO {

    @NotNull(message = "版本号不能为空")
    private Integer version;

    private String content;

    private String title;
}
