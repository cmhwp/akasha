import { get, post, put, del } from './request'
import type { CatalogNode, CreateCatalogDTO, MoveCatalogDTO } from '@/types'

// 获取目录树
export function getCatalog(kbId: number): Promise<CatalogNode[]> {
  return get(`/kbs/${kbId}/catalog`)
}

// 创建目录/文档节点
export function createCatalogNode(kbId: number, data: CreateCatalogDTO): Promise<CatalogNode> {
  return post(`/kbs/${kbId}/catalog`, data)
}

// 更新节点
export function updateCatalogNode(id: number, data: { name: string }): Promise<CatalogNode> {
  return put(`/catalog/${id}`, data)
}

// 删除节点
export function deleteCatalogNode(id: number): Promise<void> {
  return del(`/catalog/${id}`)
}

// 移动节点
export function moveCatalogNode(id: number, data: MoveCatalogDTO): Promise<void> {
  return put(`/catalog/${id}/move`, data)
}

// 批量排序
export function sortCatalog(kbId: number, sortedIds: number[]): Promise<void> {
  return put(`/kbs/${kbId}/catalog/sort`, sortedIds)
}
