package com.akasha.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateCatalogDTO {

    @Size(max = 200, message = "名称不能超过200个字符")
    private String name;

    private Integer sortOrder;
}
