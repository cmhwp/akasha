package com.akasha.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateDocDTO {

    @NotNull(message = "知识库ID不能为空")
    private Long kbId;

    @NotBlank(message = "标题不能为空")
    @Size(max = 500, message = "标题不能超过500个字符")
    private String title;

    private Long parentCatalogId = 0L;

    private String content = "";
}
