import { get } from './request'
import type { UserBasic } from '@/types'

export async function resolveUser(username: string): Promise<UserBasic | null> {
  const u = (username || '').trim()
  if (!u) return null
  return await get('/users/resolve', { params: { username: u } })
}

export async function searchUsers(keyword: string): Promise<UserBasic[]> {
  const k = (keyword || '').trim()
  if (!k) return []
  return await get('/users/search', { params: { keyword: k } })
}
