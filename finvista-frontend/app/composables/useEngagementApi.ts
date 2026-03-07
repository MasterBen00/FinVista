import { useApi } from '~/composables/useApi'

export interface WeeklySummary {
  fromDate: string
  toDate: string
  summaryCurrency: string
  income: number
  expense: number
  net: number
  savingsRate: number
  transactionCount: number
  topExpenseCategory: string
  tipEn: string
  tipBn: string
}

export interface HabitStatus {
  currentStreakDays: number
  longestStreakDays: number
  todayLogged: boolean
  badgeKey: string
  messageEn: string
  messageBn: string
}

export interface RetentionStatus {
  lastTransactionDate: string | null
  daysSinceLastTransaction: number
  risk: 'low' | 'medium' | 'high'
  messageEn: string
  messageBn: string
}

export interface TrustSignals {
  jwtCookiesHttpOnly: boolean
  refreshSessionTracking: boolean
  accountSoftDeleteEnabled: boolean
  activeSessionCount: number
  privacyMessageEn: string
  privacyMessageBn: string
}

export interface BangladeshNudge {
  key: string
  titleEn: string
  titleBn: string
  textEn: string
  textBn: string
}

export interface EngagementPreferences {
  timezone: string
  weeklySummaryEmailEnabled: boolean
  nudgeOptIn: boolean
}

export const useEngagementApi = () => {
  const { apiFetch } = useApi()

  const getWeeklySummary = (days = 7) =>
    apiFetch<WeeklySummary>('/api/engagement/weekly-summary', { query: { days } })

  const getHabitStatus = () =>
    apiFetch<HabitStatus>('/api/engagement/habit-status')

  const getRetentionStatus = () =>
    apiFetch<RetentionStatus>('/api/engagement/retention-status')

  const getTrustSignals = () =>
    apiFetch<TrustSignals>('/api/engagement/trust-signals')

  const getBangladeshNudge = () =>
    apiFetch<BangladeshNudge>('/api/engagement/bangladesh-nudge')

  const getPreferences = () =>
    apiFetch<EngagementPreferences>('/api/engagement/preferences')

  const updatePreferences = (payload: EngagementPreferences) =>
    apiFetch<EngagementPreferences>('/api/engagement/preferences', {
      method: 'PUT',
      body: payload
    })

  return {
    getWeeklySummary,
    getHabitStatus,
    getRetentionStatus,
    getTrustSignals,
    getBangladeshNudge,
    getPreferences,
    updatePreferences
  }
}
