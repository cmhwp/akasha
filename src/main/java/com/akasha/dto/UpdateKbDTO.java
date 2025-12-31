package com.akasha.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateKbDTO {

    @Size(max = 100, message = "知识库名称不能超过100个字符")
    private String name;

    @Size(max = 500, message = "描述不能超过500个字符")
    private String description;

    @Min(value = 0, message = "可见性值无效")
    @Max(value = 2, message = "可见性值无效")
    private Integer visibility;
}
