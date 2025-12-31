import { get, put, del } from './request'
import type { PageVO, User } from '@/types'

export interface AdminUser extends User {
  status: number
  admin: boolean
  createdAt: string
  updatedAt: string
}

export interface AdminListParams {
  page?: number
  size?: number
  keyword?: string
}

// 获取用户列表
export function listUsers(params: AdminListParams): Promise<PageVO<AdminUser>> {
  return get('/admin/users', { params })
}

// 更新用户状态 (启用/禁用)
export function updateUserStatus(userId: number, status: number): Promise<void> {
  return put(`/admin/users/${userId}/status`, { status })
}

// 设置/取消管理员
export function setUserAdmin(userId: number, admin: boolean): Promise<void> {
  return put(`/admin/users/${userId}/admin`, { admin })
}

// 删除用户
export function deleteUser(userId: number): Promise<void> {
  return del(`/admin/users/${userId}`)
}

// 审核模板：通过
export function approveTemplate(templateId: number): Promise<void> {
  return put(`/admin/templates/${templateId}/approve`)
}

// 审核模板：驳回
export function rejectTemplate(templateId: number, reason?: string): Promise<void> {
  const params: Record<string, any> = {}
  if (reason) params.reason = reason
  return put(`/admin/templates/${templateId}/reject`, undefined, { params })
}
