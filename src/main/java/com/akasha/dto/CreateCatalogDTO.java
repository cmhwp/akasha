package com.akasha.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateCatalogDTO {

    private Long parentId = 0L;

    @NotBlank(message = "名称不能为空")
    @Size(max = 200, message = "名称不能超过200个字符")
    private String name;

    @NotNull(message = "类型不能为空")
    @Min(value = 0, message = "类型值无效")
    @Max(value = 1, message = "类型值无效")
    private Integer type;

    private Integer sortOrder = 0;
}
