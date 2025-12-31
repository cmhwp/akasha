import { post } from './request'

export type AiTemplateGenerateRequest = {
  idea: string
  categories?: string[]
}

export type AiTemplateGenerateResponse = {
  name?: string
  description?: string
  category?: string
  tags?: string[]
  coverCopy?: string
  markdown?: string
}

export type AiTemplateReviewRequest = {
  markdown: string
  categories?: string[]
}

export type AiTemplateReviewResponse = {
  score?: number
  issues?: string[]
  placeholderSuggestions?: string[]
  suggestedCategory?: string
  suggestedTags?: string[]
  coverCopy?: string
}

export async function aiGenerateTemplate(data: AiTemplateGenerateRequest): Promise<AiTemplateGenerateResponse> {
  return await post('/ai/templates/generate', data)
}

export async function aiReviewTemplate(data: AiTemplateReviewRequest): Promise<AiTemplateReviewResponse> {
  return await post('/ai/templates/review', data)
}

