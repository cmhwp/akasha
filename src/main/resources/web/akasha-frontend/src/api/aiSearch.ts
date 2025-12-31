import { post } from './request'
import type { SearchHit } from '@/types'

export type AiSemanticSearchRequest = {
  q: string
  kbId?: number
  teamId?: number
  status?: number
  size?: number
}

export type AiSemanticSearchResponse = {
  total: number
  hits: SearchHit[]
}

export type AiKbQaRequest = {
  question: string
}

export type AiKbQaCitation = {
  docId: number
  title?: string
  quote: string
}

export type AiKbQaResponse = {
  answer: string
  citations?: AiKbQaCitation[]
}

export async function aiSemanticSearch(params: AiSemanticSearchRequest): Promise<AiSemanticSearchResponse> {
  return await post('/ai/search/semantic', params)
}

export async function aiKbQa(kbId: number, data: AiKbQaRequest): Promise<AiKbQaResponse> {
  return await post(`/ai/kbs/${kbId}/qa`, data)
}

