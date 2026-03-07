import { useApi } from '~/composables/useApi'

export interface AdminPlanPolicy {
  userId: string
  email: string
  effectivePlan: 'FREE' | 'PRO'
  aiInsightsEnabled: boolean
  advancedReportsEnabled: boolean
  familySharingEnabled: boolean
  aiDailyLimit: number
  monthlyReportExports: number
  maxHouseholdMembers: number
  maxActiveReportSchedules: number
  hasOverride: boolean
}

export interface AdminPlanOverridePayload {
  email: string
  planOverride: 'FREE' | 'PRO' | null
  aiInsightsEnabled: boolean | null
  advancedReportsEnabled: boolean | null
  familySharingEnabled: boolean | null
  aiDailyLimit: number | null
  clearOverride: boolean
}

export const usePlanAdminApi = () => {
  const { apiFetch } = useApi()

  const getPolicy = (email: string) =>
    apiFetch<AdminPlanPolicy>('/api/admin/plan-policy', {
      query: { email }
    })

  const updatePolicy = (payload: AdminPlanOverridePayload) =>
    apiFetch<AdminPlanPolicy>('/api/admin/plan-policy', {
      method: 'PUT',
      body: payload
    })

  const getCurrentPolicy = () =>
    apiFetch<AdminPlanPolicy>('/api/plan/policy')

  return { getPolicy, updatePolicy, getCurrentPolicy }
}
