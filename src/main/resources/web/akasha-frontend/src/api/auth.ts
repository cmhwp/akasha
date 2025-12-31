import { get, post, put, upload } from './request'
import type { User, LoginDTO, LoginVO, RegisterDTO, UpdateProfileDTO, ChangePasswordDTO } from '@/types'

// 用户登录
export function login(data: LoginDTO): Promise<LoginVO> {
  return post('/auth/login', data)
}

// 用户注册
export function register(data: RegisterDTO): Promise<User> {
  return post('/auth/register', data)
}

// 获取当前用户信息
export function getCurrentUser(): Promise<User> {
  return get('/auth/me')
}

// 更新个人资料
export function updateProfile(data: UpdateProfileDTO): Promise<User> {
  return put('/auth/profile', data)
}

// 修改密码
export function changePassword(data: ChangePasswordDTO): Promise<void> {
  return put('/auth/password', data)
}

// 上传头像
export function uploadAvatar(file: File): Promise<string> {
  return upload('/auth/avatar', file)
}
