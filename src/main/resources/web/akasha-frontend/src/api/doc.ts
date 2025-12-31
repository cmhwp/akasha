import { get, post, put, del, upload, download } from './request'
import type {
  Document,
  DocumentContent,
  CreateDocDTO,
  SaveDraftDTO,
  Attachment,
  DocPermission,
  AddPermissionDTO,
  Comment,
  CreateCommentDTO,
  CollabStatus,
  OnlineUser
} from '@/types'

// ==================== 文档 CRUD ====================

// 创建文档
export function createDoc(data: CreateDocDTO): Promise<Document> {
  return post('/docs', data)
}

// 获取文档元信息
export function getDoc(id: number): Promise<Document> {
  return get(`/docs/${id}`)
}

// 获取草稿内容
export function getDraft(id: number): Promise<DocumentContent> {
  return get(`/docs/${id}/draft`)
}

// 获取已发布内容
export function getPublished(id: number): Promise<DocumentContent> {
  return get(`/docs/${id}/published`)
}

// 保存草稿
export function saveDraft(id: number, data: SaveDraftDTO): Promise<Document> {
  return put(`/docs/${id}/draft`, data)
}

// 发布文档
export function publishDoc(id: number): Promise<Document> {
  return post(`/docs/${id}/publish`)
}

// 删除文档
export function deleteDoc(id: number): Promise<void> {
  return del(`/docs/${id}`)
}

// 恢复文档（从回收站）
export function restoreDoc(id: number): Promise<void> {
  return put(`/docs/${id}/restore`)
}

export function purgeDoc(id: number): Promise<void> {
  return del(`/docs/${id}/purge`)
}

// 获取回收站文档列表（按知识库）
export function getTrashDocs(kbId: number): Promise<Document[]> {
  return get(`/kbs/${kbId}/trash/docs`)
}

// ==================== 附件 ====================

// 获取附件列表
export function getAttachments(docId: number): Promise<Attachment[]> {
  return get(`/docs/${docId}/attachments`)
}

// 上传附件
export function uploadAttachment(docId: number, file: File, onProgress?: (percent: number) => void): Promise<Attachment> {
  return upload(`/docs/${docId}/attachments`, file, onProgress)
}

// 删除附件
export function deleteAttachment(attachmentId: number): Promise<void> {
  return del(`/docs/attachments/${attachmentId}`)
}

// ==================== 权限 ====================

// 获取协作者列表
export function getPermissions(docId: number): Promise<DocPermission[]> {
  return get(`/docs/${docId}/permissions`)
}

// 添加协作者
export function addPermission(docId: number, data: AddPermissionDTO): Promise<DocPermission> {
  return post(`/docs/${docId}/permissions`, data)
}

// 更新权限
export function updatePermission(permissionId: number, permission: number): Promise<void> {
  return put(`/docs/permissions/${permissionId}?permission=${permission}`)
}

// 移除协作者
export function removePermission(permissionId: number): Promise<void> {
  return del(`/docs/permissions/${permissionId}`)
}

// ==================== 评论 ====================

// 获取评论列表
export function getComments(docId: number): Promise<Comment[]> {
  return get(`/docs/${docId}/comments`)
}

// 发表评论
export function createComment(docId: number, data: CreateCommentDTO): Promise<Comment> {
  return post(`/docs/${docId}/comments`, data)
}

// 编辑评论
export function updateComment(commentId: number, content: string): Promise<Comment> {
  return put(`/comments/${commentId}`, content, {
    headers: { 'Content-Type': 'text/plain' }
  })
}

// 删除评论
export function deleteComment(commentId: number): Promise<void> {
  return del(`/comments/${commentId}`)
}

// ==================== 协作 ====================

// 获取在线用户列表
export function getOnlineUsers(docId: number): Promise<OnlineUser[]> {
  return get(`/docs/${docId}/collab/online`)
}

// 获取协作状态
export function getCollabStatus(docId: number): Promise<CollabStatus> {
  return get(`/docs/${docId}/collab/status`)
}

export interface CollabHandshakeResponse {
  mode: 'HTTP_SOLO' | 'WS_COLLAB'
  wsUrl?: string
}

// 协作握手 (按需启用 WS)
export function collabHandshake(docId: number): Promise<CollabHandshakeResponse> {
  return post(`/docs/${docId}/collab/handshake`)
}

// ==================== 导出 ====================

// 导出 Markdown
export function exportMarkdown(docId: number, filename: string): Promise<void> {
  return download(`/docs/${docId}/export/markdown`, filename)
}

// 导出 PDF
export function exportPdf(docId: number, filename: string): Promise<void> {
  return download(`/docs/${docId}/export/pdf`, filename)
}

// 导出 Word
export function exportWord(docId: number, filename: string): Promise<void> {
  return download(`/docs/${docId}/export/word`, filename)
}
