// 知识库类型
export interface KnowledgeBase {
  id: number
  teamId: number
  name: string
  description: string | null
  visibility: KbVisibility
  createdBy: number
  creatorName?: string
  docCount?: number
  createdAt?: string
  updatedAt?: string
}

// 知识库可见性
export type KbVisibility = 0 | 1 | 2 // 0-私有 1-团队可见 2-公开

// 创建知识库请求
export interface CreateKbDTO {
  teamId: number
  name: string
  description?: string
  visibility?: KbVisibility
}

// 更新知识库请求
export interface UpdateKbDTO {
  name?: string
  description?: string
  visibility?: KbVisibility
}
