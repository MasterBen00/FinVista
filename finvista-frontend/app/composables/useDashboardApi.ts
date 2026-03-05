import type { DashboardSummary } from '~/types/dashboard'
import { useApi } from '~/composables/useApi'

export const useDashboardApi = () => {
  const { apiFetch } = useApi()

  const getSummary = (months = 12) =>
    apiFetch<DashboardSummary>('/api/dashboard/summary', {
      query: { months }
    })

  return { getSummary }
}
