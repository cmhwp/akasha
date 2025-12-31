package com.akasha.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MoveCatalogDTO {

    @NotNull(message = "目标父目录ID不能为空")
    private Long targetParentId;

    private Integer sortOrder;
}
