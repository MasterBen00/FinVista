import { useApi } from '~/composables/useApi'

export interface AdminOverview {
  totalUsers: number
  proUsers: number
  freeUsers: number
  households: number
  transactionsThisMonth: number
  failedEmailDeliveries: number
}

export interface AdminPageResponse<T> {
  items: T[]
  totalElements: number
  totalPages: number
  page: number
  size: number
}

export interface AdminUser {
  id: string
  email: string
  fullName: string
  defaultCurrency: string
  language: string
  plan: 'FREE' | 'PRO'
  createdAt: string
}

export interface AdminAuditLog {
  id: string
  actorUserId: string | null
  actorEmail: string | null
  action: string
  targetType: string | null
  targetId: string | null
  status: 'SUCCESS' | 'FAILED'
  message: string | null
  metadataJson: string | null
  createdAt: string
}

export interface AdminEmailDelivery {
  id: string
  userId: string | null
  toEmail: string
  templateKey: string
  provider: string
  status: 'PENDING' | 'SENT' | 'DELIVERED' | 'BOUNCED' | 'FAILED'
  providerMessageId: string | null
  errorMessage: string | null
  attemptCount: number
  lastAttemptAt: string | null
  createdAt: string
}

export interface AdminRuntimeConfig {
  billingProvider: string
  billingCurrency: string
  billingProMonthlyPrice: string
  mailProvider: string
  mailFailoverOrder: string
  redisRateLimitEnabled: boolean
  redisRateLimitPrefix: string
  recurringCron: string
  currencySyncCron: string
}

export const useAdminApi = () => {
  const { apiFetch } = useApi()

  const getOverview = () => apiFetch<AdminOverview>('/api/admin/overview')

  const getUsers = (query: { search?: string; page?: number; size?: number } = {}) =>
    apiFetch<AdminPageResponse<AdminUser>>('/api/admin/users', { query })

  const getAuditLogs = (query: { page?: number; size?: number } = {}) =>
    apiFetch<AdminPageResponse<AdminAuditLog>>('/api/admin/audit-logs', { query })

  const getEmailDeliveries = (query: { page?: number; size?: number } = {}) =>
    apiFetch<AdminPageResponse<AdminEmailDelivery>>('/api/admin/email-deliveries', { query })

  const getRuntimeConfig = () =>
    apiFetch<AdminRuntimeConfig>('/api/admin/runtime-config')

  const exportAuditLogsCsv = async () => {
    const data = await apiFetch<ArrayBuffer>('/api/admin/audit-logs/export.csv', {
      responseType: 'arrayBuffer'
    } as any)
    return new Blob([data], { type: 'text/csv;charset=utf-8' })
  }

  return { getOverview, getUsers, getAuditLogs, getEmailDeliveries, getRuntimeConfig, exportAuditLogsCsv }
}
