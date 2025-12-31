package com.akasha.service;

import com.akasha.dto.CreateCommentDTO;
import com.akasha.vo.CommentVO;

import java.util.List;

public interface CommentService {

    List<CommentVO> getComments(Long docId);

    CommentVO createComment(Long docId, CreateCommentDTO dto);

    CommentVO updateComment(Long commentId, String content);

    void deleteComment(Long commentId);
}
