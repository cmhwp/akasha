import { del, get, post, put } from './request'
import type { Document } from '@/types'

export interface Template {
  id: number
  name: string
  description: string | null
  category: string | null
  coverUrl: string | null
  isSystem: boolean
  status: number
  approvedBy?: number | null
  approvedAt?: string | null
  rejectReason?: string | null
  createdBy: number
  creatorName: string | null
  createdAt: string
}

export interface CreateTemplateDTO {
  name: string
  description?: string
  category?: string
  coverUrl?: string
  content: string
}

export type UpdateTemplateDTO = CreateTemplateDTO

// 获取模板列表
export function getTemplates(category?: string): Promise<Template[]> {
  return get('/templates', { params: { category } })
}

// 获取模板内容
export function getTemplate(id: number): Promise<{ id: number; name: string; description: string | null; category: string | null; coverUrl: string | null; status: number; content: string }> {
  return get(`/templates/${id}`)
}

// 从模板创建文档
export function createDocFromTemplate(templateId: number, kbId: number, parentCatalogId?: number, title?: string): Promise<Document> {
  const params: Record<string, any> = { kbId }
  if (parentCatalogId) params.parentCatalogId = parentCatalogId
  if (title) params.title = title
  return post(`/templates/${templateId}/create-doc`, undefined, { params })
}

// 创建模板
export function createTemplate(data: CreateTemplateDTO): Promise<Template> {
  return post('/templates', data)
}

// 上传模板封面（存 MinIO）
export function uploadTemplateCover(file: File): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  return post('/templates/cover', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 更新模板
export function updateTemplate(id: number, data: UpdateTemplateDTO): Promise<Template> {
  return put(`/templates/${id}`, data)
}

// 删除模板
export function deleteTemplate(id: number): Promise<void> {
  return del(`/templates/${id}`)
}
