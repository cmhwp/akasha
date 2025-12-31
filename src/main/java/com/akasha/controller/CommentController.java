package com.akasha.controller;

import com.akasha.common.result.Result;
import com.akasha.dto.CreateCommentDTO;
import com.akasha.service.CommentService;
import com.akasha.vo.CommentVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/api/docs/{docId}/comments")
    public Result<List<CommentVO>> getComments(@PathVariable Long docId) {
        List<CommentVO> comments = commentService.getComments(docId);
        return Result.success(comments);
    }

    @PostMapping("/api/docs/{docId}/comments")
    public Result<CommentVO> createComment(@PathVariable Long docId,
                                            @Valid @RequestBody CreateCommentDTO dto) {
        CommentVO vo = commentService.createComment(docId, dto);
        return Result.success(vo);
    }

    @PutMapping("/api/comments/{commentId}")
    public Result<CommentVO> updateComment(@PathVariable Long commentId,
                                            @RequestBody String content) {
        CommentVO vo = commentService.updateComment(commentId, content);
        return Result.success(vo);
    }

    @DeleteMapping("/api/comments/{commentId}")
    public Result<Void> deleteComment(@PathVariable Long commentId) {
        commentService.deleteComment(commentId);
        return Result.success();
    }
}
