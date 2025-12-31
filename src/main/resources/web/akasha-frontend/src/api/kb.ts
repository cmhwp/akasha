import { get, post, put, del } from './request'
import type { KnowledgeBase, CreateKbDTO, UpdateKbDTO } from '@/types'

// 创建知识库
export function createKb(data: CreateKbDTO): Promise<KnowledgeBase> {
  return post('/kbs', data)
}

// 获取团队下的知识库列表
export function getTeamKbs(teamId: number): Promise<KnowledgeBase[]> {
  return get(`/kbs/team/${teamId}`)
}

// 获取知识库详情
export function getKb(id: number): Promise<KnowledgeBase> {
  return get(`/kbs/${id}`)
}

// 更新知识库
export function updateKb(id: number, data: UpdateKbDTO): Promise<KnowledgeBase> {
  return put(`/kbs/${id}`, data)
}

// 删除知识库
export function deleteKb(id: number): Promise<void> {
  return del(`/kbs/${id}`)
}
