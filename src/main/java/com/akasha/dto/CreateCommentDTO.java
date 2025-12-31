package com.akasha.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateCommentDTO {

    private Long parentId = 0L;

    @NotBlank(message = "评论内容不能为空")
    @Size(max = 2000, message = "评论内容不能超过2000个字符")
    private String content;

    @Size(max = 500, message = "引用内容不能超过500个字符")
    private String quoteText;
}
