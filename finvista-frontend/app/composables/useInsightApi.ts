import type { InsightItem, InsightStatus } from '~/types/insight'
import { useApi } from '~/composables/useApi'

export const useInsightApi = () => {
  const { apiFetch } = useApi()

  const getInsights = (days = 60) =>
    apiFetch<InsightItem[]>('/api/insights', {
      query: { days }
    })

  const getInsightStatus = () =>
    apiFetch<InsightStatus>('/api/insights/status')

  return { getInsights, getInsightStatus }
}
