import { post } from './request'

export type AiDocTask =
  | 'CONTINUE'
  | 'REWRITE'
  | 'POLISH'
  | 'SUMMARY'
  | 'TRANSLATE'
  | 'TITLE'
  | 'OUTLINE'
  | 'EXPLAIN'
  | 'KEYPOINTS'
  | 'QA_CITE'

export type AiDocRequest = {
  task: AiDocTask
  docContent: string
  selection?: string
  prompt?: string
  targetLang?: string
}

export type AiDocCitation = {
  quote: string
  start?: number
  end?: number
}

export type AiDocResponse = {
  output: string
  citations?: AiDocCitation[]
}

export async function runDocAi(docId: number, data: AiDocRequest): Promise<AiDocResponse> {
  return await post(`/ai/docs/${docId}/run`, data)
}

