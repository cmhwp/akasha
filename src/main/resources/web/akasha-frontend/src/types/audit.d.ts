import type { UserBasic } from './user.d'
import type { PageVO } from './api.d'

export interface AuditLog {
  id: number
  teamId: number
  kbId: number | null
  docId: number | null
  action: string
  detail: string | null
  actor: UserBasic | null
  target: UserBasic | null
  createdAt: string
}

export type AuditLogPage = PageVO<AuditLog>
