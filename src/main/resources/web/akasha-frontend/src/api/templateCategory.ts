import { del, get, post, put } from './request'

export interface TemplateCategory {
  id: number
  name: string
  description: string | null
  sortOrder: number
  createdBy: number | null
  createdAt: string
}

export interface UpsertTemplateCategoryDTO {
  name: string
  description?: string
  sortOrder?: number
}

export function listTemplateCategories(): Promise<TemplateCategory[]> {
  return get('/template-categories')
}

export function createTemplateCategory(data: UpsertTemplateCategoryDTO): Promise<TemplateCategory> {
  return post('/admin/template-categories', data)
}

export function updateTemplateCategory(id: number, data: UpsertTemplateCategoryDTO): Promise<TemplateCategory> {
  return put(`/admin/template-categories/${id}`, data)
}

export function deleteTemplateCategory(id: number): Promise<void> {
  return del(`/admin/template-categories/${id}`)
}

