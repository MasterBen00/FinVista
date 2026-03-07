import { useApi } from '~/composables/useApi'

export interface AdminOverview {
  totalUsers: number
  proUsers: number
  freeUsers: number
  households: number
  transactionsThisMonth: number
  failedEmailDeliveries: number
  openSupportTickets: number
  overdueSupportTickets: number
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
  role: 'USER' | 'ADMIN'
  suspended: boolean
  createdAt: string
}

export interface AdminUserDetail {
  id: string
  email: string
  fullName: string
  defaultCurrency: string
  language: string
  timezone: string
  plan: 'FREE' | 'PRO'
  role: 'USER' | 'ADMIN'
  suspended: boolean
  suspendedReason: string | null
  suspendedAt: string | null
  weeklySummaryEmailEnabled: boolean
  nudgeOptIn: boolean
  totalTransactions: number
  lastTransactionDate: string | null
  totalSessions: number
  activeSessions: number
  createdAt: string
}

export interface AdminUser360EventItem {
  createdAt: string
  action: string
  status: 'SUCCESS' | 'FAILED'
  message: string | null
}

export interface AdminUser360 {
  id: string
  maskedEmail: string
  fullName: string
  plan: 'FREE' | 'PRO'
  role: 'USER' | 'ADMIN'
  defaultCurrency: string
  language: string
  timezone: string
  suspended: boolean
  createdAt: string
  totalTransactions: number
  lastTransactionDate: string | null
  totalSessions: number
  activeSessions: number
  supportTicketCount: number
  unresolvedSupportTicketCount: number
  weeklySummaryEmailEnabled: boolean
  nudgeOptIn: boolean
  recentEvents: AdminUser360EventItem[]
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

export interface AdminAnalyticsFunnelStage {
  key: string
  label: string
  users: number
  conversionFromPreviousPercent: number
}

export interface AdminAnalyticsEventCount {
  eventName: string
  total: number
}

export interface AdminAnalyticsOverview {
  fromDate: string
  toDate: string
  funnel: AdminAnalyticsFunnelStage[]
  topEvents: AdminAnalyticsEventCount[]
}

export const useAdminApi = () => {
  const { apiFetch } = useApi()

  const getOverview = () => apiFetch<AdminOverview>('/api/admin/overview')

  const getUsers = (query: { search?: string; page?: number; size?: number } = {}) =>
    apiFetch<AdminPageResponse<AdminUser>>('/api/admin/users', { query })

  const getUserDetail = (id: string) =>
    apiFetch<AdminUserDetail>(`/api/admin/users/${id}`)

  const getUser360 = (id: string, purpose: string) =>
    apiFetch<AdminUser360>(`/api/admin/users/${id}/overview`, {
      query: { purpose }
    })

  const suspendUser = (id: string, reason: string) =>
    apiFetch<AdminUserDetail>(`/api/admin/users/${id}/suspend`, {
      method: 'POST',
      body: { reason }
    })

  const reactivateUser = (id: string) =>
    apiFetch<AdminUserDetail>(`/api/admin/users/${id}/reactivate`, { method: 'POST' })

  const revokeUserSessions = (id: string) =>
    apiFetch<AdminUserDetail>(`/api/admin/users/${id}/revoke-sessions`, { method: 'POST' })

  const updateUserRole = (id: string, role: 'USER' | 'ADMIN') =>
    apiFetch<AdminUserDetail>(`/api/admin/users/${id}/role`, {
      method: 'PUT',
      body: { role }
    })

  const updateUserPlan = (id: string, plan: 'FREE' | 'PRO') =>
    apiFetch<AdminUserDetail>(`/api/admin/users/${id}/plan`, {
      method: 'PUT',
      body: { plan }
    })

  const getAuditLogs = (query: {
    status?: 'SUCCESS' | 'FAILED'
    action?: string
    actorEmail?: string
    search?: string
    fromDate?: string
    toDate?: string
    page?: number
    size?: number
  } = {}) =>
    apiFetch<AdminPageResponse<AdminAuditLog>>('/api/admin/audit-logs', { query })

  const getUser360AccessLogs = (query: { actorEmail?: string; page?: number; size?: number } = {}) =>
    apiFetch<AdminPageResponse<AdminAuditLog>>('/api/admin/user-360-access-logs', { query })

  const getEmailDeliveries = (query: { page?: number; size?: number } = {}) =>
    apiFetch<AdminPageResponse<AdminEmailDelivery>>('/api/admin/email-deliveries', { query })

  const getRuntimeConfig = () =>
    apiFetch<AdminRuntimeConfig>('/api/admin/runtime-config')

  const getAnalyticsOverview = (query: { fromDate?: string; toDate?: string } = {}) =>
    apiFetch<AdminAnalyticsOverview>('/api/admin/analytics/overview', { query })

  const triggerOpsTestAlert = () =>
    apiFetch<void>('/api/system/ops/alerts/test', { method: 'POST' })

  const exportAuditLogsCsv = async (query: {
    status?: 'SUCCESS' | 'FAILED'
    action?: string
    actorEmail?: string
    search?: string
    fromDate?: string
    toDate?: string
  } = {}) => {
    const data = await apiFetch<ArrayBuffer>('/api/admin/audit-logs/export.csv', {
      query,
      responseType: 'arrayBuffer'
    } as any)
    return new Blob([data], { type: 'text/csv;charset=utf-8' })
  }

  return {
    getOverview,
    getUsers,
    getUserDetail,
    getUser360,
    suspendUser,
    reactivateUser,
    revokeUserSessions,
    updateUserRole,
    updateUserPlan,
    getAuditLogs,
    getUser360AccessLogs,
    getEmailDeliveries,
    getRuntimeConfig,
    getAnalyticsOverview,
    exportAuditLogsCsv,
    triggerOpsTestAlert
  }
}
