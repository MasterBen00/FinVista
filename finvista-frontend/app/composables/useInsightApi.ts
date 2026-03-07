import type {
  InsightAction,
  InsightAnomaly,
  InsightItem,
  InsightStatus,
  CashflowForecast
} from '~/types/insight'
import { useApi } from '~/composables/useApi'

export const useInsightApi = () => {
  const { apiFetch } = useApi()

  const getInsights = (days = 60) =>
    apiFetch<InsightItem[]>('/api/insights', {
      query: { days }
    })

  const getInsightStatus = () =>
    apiFetch<InsightStatus>('/api/insights/status')

  const getActions = () =>
    apiFetch<InsightAction[]>('/api/insights/actions')

  const getForecast = (days = 30) =>
    apiFetch<CashflowForecast>('/api/insights/forecast', {
      query: { days }
    })

  const getAnomalies = () =>
    apiFetch<InsightAnomaly[]>('/api/insights/anomalies')

  return { getInsights, getInsightStatus, getActions, getForecast, getAnomalies }
}
