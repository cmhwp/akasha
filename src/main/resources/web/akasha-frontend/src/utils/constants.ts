// 错误码常量
export const ResultCode = {
  SUCCESS: 200,
  FAIL: 500,

  // 认证相关 (1001-1099)
  UNAUTHORIZED: 1001,
  FORBIDDEN: 1002,
  LOGIN_ERROR: 1003,
  USER_NOT_FOUND: 1004,
  USER_DISABLED: 1005,
  USERNAME_EXISTS: 1006,
  EMAIL_EXISTS: 1007,
  PASSWORD_ERROR: 1008,
  NOT_ADMIN: 1009,

  // 参数相关 (1100-1199)
  PARAM_ERROR: 1100,
  VALIDATION_ERROR: 1101,

  // 资源相关 (1200-1299)
  RESOURCE_NOT_FOUND: 1200,
  RESOURCE_CONFLICT: 1201,

  // 文档相关 (1300-1399)
  DOC_NOT_FOUND: 1300,
  DOC_VERSION_CONFLICT: 1301,
  DOC_NO_PERMISSION: 1302,

  // 团队相关 (1400-1499)
  TEAM_NOT_FOUND: 1400,
  NOT_TEAM_MEMBER: 1401,
  TEAM_NO_PERMISSION: 1402,

  // 知识库相关 (1500-1599)
  KB_NOT_FOUND: 1500,
  KB_NO_PERMISSION: 1501
} as const

// 团队角色
export const TeamRoles = {
  OWNER: 'owner',
  ADMIN: 'admin',
  MEMBER: 'member',
  GUEST: 'guest'
} as const

// 知识库可见性
export const KbVisibility = {
  PRIVATE: 0,
  TEAM: 1,
  PUBLIC: 2
} as const

export const KbVisibilityLabels: Record<number, string> = {
  0: '私有',
  1: '团队可见',
  2: '公开'
}

// 文档状态
export const DocStatus = {
  DRAFT: 0,
  PUBLISHED: 1,
  ARCHIVED: 2
} as const

export const DocStatusLabels: Record<number, string> = {
  0: '草稿',
  1: '已发布',
  2: '已归档'
}

// 权限等级
export const PermissionLevel = {
  READ: 1,
  EDIT: 2,
  MANAGE: 3
} as const

export const PermissionLabels: Record<number, string> = {
  1: '只读',
  2: '编辑',
  3: '管理'
}

// 目录类型
export const CatalogType = {
  FOLDER: 0,
  DOC: 1
} as const

// 协作模式
export const CollabMode = {
  HTTP: 0,
  WEBSOCKET: 1
} as const

// 文件上传限制
export const FileUploadLimits = {
  AVATAR_MAX_SIZE: 5 * 1024 * 1024, // 5MB
  ATTACHMENT_MAX_SIZE: 50 * 1024 * 1024, // 50MB
  IMAGE_TYPES: ['image/jpeg', 'image/png', 'image/gif', 'image/webp'],
  DOC_TYPES: ['application/pdf', 'application/msword', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document']
}
