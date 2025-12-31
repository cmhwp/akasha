package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.dto.CreateCommentDTO;
import com.akasha.entity.*;
import com.akasha.mapper.*;
import com.akasha.service.CommentService;
import com.akasha.vo.CommentVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final DocCommentMapper commentMapper;
    private final DocumentMapper documentMapper;
    private final KnowledgeBaseMapper kbMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final SysUserMapper userMapper;

    @Override
    public List<CommentVO> getComments(Long docId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        checkDocAccess(docId, currentUserId);

        List<DocComment> allComments = commentMapper.selectList(
                new LambdaQueryWrapper<DocComment>()
                        .eq(DocComment::getDocId, docId)
                        .eq(DocComment::getDeleted, 0)
                        .orderByAsc(DocComment::getCreatedAt)
        );

        List<Long> userIds = allComments.stream()
                .map(DocComment::getCreatedBy)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() :
                userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, u -> u));

        return buildCommentTree(allComments, 0L, userMap);
    }

    @Override
    @Transactional
    public CommentVO createComment(Long docId, CreateCommentDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        checkDocAccess(docId, currentUserId);

        // Check parent comment exists if not root
        if (dto.getParentId() != null && dto.getParentId() > 0) {
            DocComment parent = commentMapper.selectOne(
                    new LambdaQueryWrapper<DocComment>()
                            .eq(DocComment::getId, dto.getParentId())
                            .eq(DocComment::getDocId, docId)
                            .eq(DocComment::getDeleted, 0)
            );
            if (parent == null) {
                throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "父评论不存在");
            }
        }

        DocComment comment = new DocComment();
        comment.setDocId(docId);
        comment.setParentId(dto.getParentId() != null ? dto.getParentId() : 0L);
        comment.setContent(dto.getContent());
        comment.setQuoteText(dto.getQuoteText());
        comment.setCreatedBy(currentUserId);
        comment.setDeleted(0);
        commentMapper.insert(comment);

        SysUser user = userMapper.selectById(currentUserId);
        return convertToVO(comment, user);
    }

    @Override
    @Transactional
    public CommentVO updateComment(Long commentId, String content) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        DocComment comment = commentMapper.selectOne(
                new LambdaQueryWrapper<DocComment>()
                        .eq(DocComment::getId, commentId)
                        .eq(DocComment::getDeleted, 0)
        );
        if (comment == null) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "评论不存在");
        }

        // Only creator can update
        if (!comment.getCreatedBy().equals(currentUserId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能编辑自己的评论");
        }

        comment.setContent(content);
        commentMapper.updateById(comment);

        SysUser user = userMapper.selectById(currentUserId);
        return convertToVO(comment, user);
    }

    @Override
    @Transactional
    public void deleteComment(Long commentId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        DocComment comment = commentMapper.selectOne(
                new LambdaQueryWrapper<DocComment>()
                        .eq(DocComment::getId, commentId)
                        .eq(DocComment::getDeleted, 0)
        );
        if (comment == null) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "评论不存在");
        }

        // Check permission: creator or team admin
        if (!comment.getCreatedBy().equals(currentUserId)) {
            Document doc = documentMapper.selectById(comment.getDocId());
            if (doc != null) {
                KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
                if (kb != null) {
                    TeamMember member = teamMemberMapper.selectOne(
                            new LambdaQueryWrapper<TeamMember>()
                                    .eq(TeamMember::getTeamId, kb.getTeamId())
                                    .eq(TeamMember::getUserId, currentUserId)
                    );
                    if (member == null || !member.isAdmin()) {
                        throw new BusinessException(ResultCode.FORBIDDEN, "没有权限删除此评论");
                    }
                }
            }
        }

        // Soft delete comment and all replies
        deleteCommentRecursively(commentId);
    }

    private void deleteCommentRecursively(Long commentId) {
        // Delete replies first
        List<DocComment> replies = commentMapper.selectList(
                new LambdaQueryWrapper<DocComment>()
                        .eq(DocComment::getParentId, commentId)
                        .eq(DocComment::getDeleted, 0)
        );
        for (DocComment reply : replies) {
            deleteCommentRecursively(reply.getId());
        }

        // Soft delete current
        commentMapper.update(null,
                new LambdaUpdateWrapper<DocComment>()
                        .eq(DocComment::getId, commentId)
                        .set(DocComment::getDeleted, 1)
        );
    }

    private void checkDocAccess(Long docId, Long userId) {
        Document doc = documentMapper.selectOne(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getId, docId)
                        .eq(Document::getDeleted, 0)
        );
        if (doc == null) {
            throw new BusinessException(ResultCode.DOC_NOT_FOUND);
        }

        KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
        if (kb == null) {
            throw new BusinessException(ResultCode.KB_NOT_FOUND);
        }

        TeamMember member = teamMemberMapper.selectOne(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, kb.getTeamId())
                        .eq(TeamMember::getUserId, userId)
        );
        if (member == null) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }

        // Enforce KB visibility: private KB is only accessible by KB creator or team admin/owner
        if (kb.isPrivate() && (kb.getCreatedBy() == null || !kb.getCreatedBy().equals(userId)) && !member.isAdmin()) {
            throw new BusinessException(ResultCode.KB_PERMISSION_DENIED);
        }
    }

    private List<CommentVO> buildCommentTree(List<DocComment> allComments, Long parentId, Map<Long, SysUser> userMap) {
        Map<Long, List<DocComment>> childrenMap = allComments.stream()
                .collect(Collectors.groupingBy(DocComment::getParentId));

        Map<Long, DocComment> commentMap = allComments.stream()
                .collect(Collectors.toMap(DocComment::getId, c -> c));

        return buildTreeRecursive(childrenMap, commentMap, parentId, userMap);
    }

    private List<CommentVO> buildTreeRecursive(Map<Long, List<DocComment>> childrenMap,
                                                Map<Long, DocComment> commentMap,
                                                Long parentId,
                                                Map<Long, SysUser> userMap) {
        List<DocComment> children = childrenMap.getOrDefault(parentId, new ArrayList<>());
        return children.stream()
                .map(comment -> {
                    CommentVO vo = convertToVO(comment, userMap.get(comment.getCreatedBy()));

                    // 填充回复目标信息（用于@提及显示）
                    if (comment.getParentId() != null && comment.getParentId() > 0) {
                        DocComment parentComment = commentMap.get(comment.getParentId());
                        if (parentComment != null) {
                            vo.setReplyToId(parentComment.getId());
                            SysUser replyToUser = userMap.get(parentComment.getCreatedBy());
                            if (replyToUser != null) {
                                vo.setReplyToName(replyToUser.getNickname() != null ?
                                    replyToUser.getNickname() : replyToUser.getUsername());
                            }
                        }
                    }

                    vo.setReplies(buildTreeRecursive(childrenMap, commentMap, comment.getId(), userMap));
                    return vo;
                })
                .collect(Collectors.toList());
    }

    private CommentVO convertToVO(DocComment comment, SysUser user) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setDocId(comment.getDocId());
        vo.setParentId(comment.getParentId());
        vo.setContent(comment.getContent());
        vo.setQuoteText(comment.getQuoteText());
        vo.setCreatedBy(comment.getCreatedBy());
        vo.setCreatedAt(comment.getCreatedAt());
        vo.setUpdatedAt(comment.getUpdatedAt());

        if (user != null) {
            vo.setCreatorName(user.getNickname() != null ? user.getNickname() : user.getUsername());
            vo.setCreatorAvatar(user.getAvatar());
        }

        return vo;
    }
}
