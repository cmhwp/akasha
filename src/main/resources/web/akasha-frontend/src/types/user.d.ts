// 用户类型
export interface User {
  id: number
  username: string
  nickname: string | null
  email: string | null
  avatar: string | null
  status?: number
  isAdmin?: number
  admin?: boolean
  createdAt?: string
}

export interface UserBasic {
  id: number
  username: string
  nickname: string | null
  avatar: string | null
}

// 登录请求
export interface LoginDTO {
  username: string
  password: string
}

// 登录响应
export interface LoginVO {
  token: string
  user: User
}

// 注册请求
export interface RegisterDTO {
  username: string
  password: string
  nickname?: string
  email?: string
}

// 更新资料请求
export interface UpdateProfileDTO {
  nickname?: string
  email?: string
  avatar?: string
}

// 修改密码请求
export interface ChangePasswordDTO {
  oldPassword: string
  newPassword: string
}
