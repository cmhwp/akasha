// 目录节点类型
export interface CatalogNode {
  id: number
  kbId: number
  parentId: number
  name: string
  type: CatalogType
  docId: number | null
  sortOrder: number
  children?: CatalogNode[]
  createdAt?: string
  updatedAt?: string
}

// 目录类型
export type CatalogType = 0 | 1 // 0-目录 1-文档引用

// 创建目录节点请求
export interface CreateCatalogDTO {
  parentId?: number
  name: string
  type: CatalogType
}

// 移动节点请求
export interface MoveCatalogDTO {
  targetParentId: number
  sortOrder?: number
}

// 文档类型
export interface Document {
  id: number
  kbId: number
  title: string
  status: DocStatus
  version: number
  collabMode: CollabMode
  wordCount: number
  createdBy: number
  creatorName?: string
  draftUpdatedAt?: string
  draftUpdatedBy?: number
  publishedAt?: string
  publishedBy?: number
  createdAt?: string
  updatedAt?: string
}

// 文档内容
export interface DocumentContent {
  id: number
  title: string
  content: string
  version: number
}

// 文档状态
export type DocStatus = 0 | 1 | 2 // 0-草稿 1-已发布 2-已归档

// 协作模式
export type CollabMode = 0 | 1 // 0-HTTP乐观锁 1-WebSocket实时协作

// 创建文档请求
export interface CreateDocDTO {
  kbId: number
  title: string
  content?: string
  parentCatalogId?: number
}

// 保存草稿请求
export interface SaveDraftDTO {
  title?: string
  content?: string
  version: number
}

// 附件类型
export interface Attachment {
  id: number
  docId: number
  filename: string
  fileSize: number
  mimeType: string
  url: string
  createdBy: number
  createdAt: string
}

// 文档权限
export interface DocPermission {
  id: number
  docId: number
  userId: number
  username: string
  nickname: string | null
  avatar: string | null
  permission: PermissionLevel
  invitedBy: number
  createdAt: string
}

// 权限等级
export type PermissionLevel = 1 | 2 | 3 // 1-只读 2-编辑 3-管理

// 添加协作者请求
export interface AddPermissionDTO {
  userId: number
  permission: PermissionLevel
}

// 评论类型
export interface Comment {
  id: number
  docId: number
  parentId: number
  content: string
  quoteText: string | null
  createdBy: number
  creatorName?: string
  creatorAvatar?: string
  replyToName?: string // 回复的目标用户名（用于@提及显示）
  replyToId?: number // 回复的目标评论ID
  replies?: Comment[] // 子评论列表
  createdAt: string
  updatedAt: string
}

// 控制台：近期文档
export interface RecentDoc {
  docId: number
  kbId: number
  kbName: string | null
  title: string
  updatedAt: string
  draftUpdatedAt: string | null
}

// 发表评论请求
export interface CreateCommentDTO {
  content: string
  parentId?: number
  quoteText?: string
}

// 搜索结果
export interface SearchHit {
  id: number
  title: string
  highlight: string
  kbId: number
  kbName: string
  teamId: number
  teamName: string
  status: DocStatus
  creatorName: string
  createdAt: string
  score: number
}

// 在线用户
export interface OnlineUser {
  userId: number
  username: string
  nickname: string | null
  avatar: string | null
  color?: string
  cursor?: { line?: number; column?: number; offset?: number }
  selection?: { startLine?: number; startColumn?: number; endLine?: number; endColumn?: number; startOffset?: number; endOffset?: number }
}

// 协作状态
export interface CollabStatus {
  onlineCount: number
  useWebSocket: boolean
  collabMode: 'http' | 'websocket'
}
