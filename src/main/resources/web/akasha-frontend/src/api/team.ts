import { get, post, put, del } from './request'
import type { Team, TeamMember, CreateTeamDTO, AddMemberDTO, UpdateMemberRoleDTO, AuditLogPage, RecentDoc, TeamCapabilities } from '@/types'

// 创建团队
export function createTeam(data: CreateTeamDTO): Promise<Team> {
  return post('/teams', data)
}

// 获取我的团队列表
export function getMyTeams(): Promise<Team[]> {
  return get('/teams')
}

// 获取团队详情
export function getTeam(id: number): Promise<Team> {
  return get(`/teams/${id}`)
}

// 更新团队信息
export function updateTeam(id: number, data: Partial<CreateTeamDTO>): Promise<Team> {
  return put(`/teams/${id}`, data)
}

// 解散团队
export function deleteTeam(id: number): Promise<void> {
  return del(`/teams/${id}`)
}

// 获取团队成员列表
export function getTeamMembers(teamId: number): Promise<TeamMember[]> {
  return get(`/teams/${teamId}/members`)
}

// 添加团队成员
export function addTeamMember(teamId: number, data: AddMemberDTO): Promise<TeamMember> {
  return post(`/teams/${teamId}/members`, data)
}

// 更新成员角色
export function updateMemberRole(teamId: number, userId: number, data: UpdateMemberRoleDTO): Promise<void> {
  return put(`/teams/${teamId}/members/${userId}`, data)
}

// 移除成员
export function removeMember(teamId: number, userId: number): Promise<void> {
  return del(`/teams/${teamId}/members/${userId}`)
}

// 审计日志（仅空间管理员/Owner可见）
export function getTeamAuditLogs(teamId: number, params?: {
  page?: number
  size?: number
  action?: string
  kbId?: number
  docId?: number
}): Promise<AuditLogPage> {
  return get(`/teams/${teamId}/audit-logs`, { params })
}

// 近期文档（控制台用）
export function getTeamRecentDocs(teamId: number, limit = 12): Promise<RecentDoc[]> {
  return get(`/teams/${teamId}/recent/docs`, { params: { limit } })
}

export function getTeamCapabilities(teamId: number): Promise<TeamCapabilities> {
  return get(`/teams/${teamId}/capabilities`)
}
