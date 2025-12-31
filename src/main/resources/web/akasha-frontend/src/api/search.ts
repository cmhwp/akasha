import { get } from './request'
import type { SearchHit, SearchResponse } from '@/types'

export interface SearchParams {
  q: string
  kbId?: number
  teamId?: number
  status?: number
  page?: number
  size?: number
}

// 全文搜索
export function search(params: SearchParams): Promise<SearchResponse<SearchHit>> {
  return get('/search', { params })
}
