import type { UserProfile } from '~/types/auth'
import { useApi } from '~/composables/useApi'

export const useBillingApi = () => {
  const { apiFetch } = useApi()

  const getPlan = () => apiFetch<UserProfile>('/api/billing/plan')
  const upgrade = () => apiFetch<UserProfile>('/api/billing/upgrade', { method: 'POST' })
  const downgrade = () => apiFetch<UserProfile>('/api/billing/downgrade', { method: 'POST' })

  return { getPlan, upgrade, downgrade }
}
