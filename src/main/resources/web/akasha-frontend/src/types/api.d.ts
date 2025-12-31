// API 响应类型
export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data: T
}

// 分页响应
export interface PageResponse<T> {
  total: number
  pages: number
  current: number
  size: number
  records: T[]
}

// 后端 PageVO 分页响应 (用于管理后台等)
export interface PageVO<T> {
  page: number
  size: number
  total: number
  records: T[]
}

// 搜索响应
export interface SearchResponse<T> {
  total: number
  hits: T[]
}
