// 团队类型
export interface Team {
  id: number
  name: string
  description: string | null
  avatar: string | null
  ownerId: number
  ownerName?: string
  memberCount?: number
  myRole?: TeamRole
  createdAt?: string
  updatedAt?: string
}

// 团队成员
export interface TeamMember {
  id: number
  userId: number
  username: string
  nickname: string | null
  avatar: string | null
  role: TeamRole
  joinedAt: string
}

// 团队角色
export type TeamRole = 'owner' | 'admin' | 'member' | 'guest'

// 空间角色能力矩阵（后端固化后下发给前端）
export interface TeamCapabilities {
  teamId: number
  myRole: TeamRole
  canManageTeam: boolean
  canDeleteTeam: boolean
  canManageMembers: boolean
  canCreateKb: boolean
  canViewAuditLogs: boolean
}

// 创建团队请求
export interface CreateTeamDTO {
  name: string
  description?: string
  avatar?: string
}

// 添加成员请求
export interface AddMemberDTO {
  userId: number
  role: TeamRole
}

// 更新成员角色请求
export interface UpdateMemberRoleDTO {
  role: TeamRole
}
