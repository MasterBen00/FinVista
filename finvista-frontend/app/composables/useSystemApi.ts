import type { CurrencySyncStatus, OpsReadinessStatus, RetentionStatus } from '~/types/system'
import { useApi } from '~/composables/useApi'

export const useSystemApi = () => {
  const { apiFetch } = useApi()

  const getCurrencySyncStatus = () =>
    apiFetch<CurrencySyncStatus>('/api/system/currency-sync/status')

  const getRetentionStatus = () =>
    apiFetch<RetentionStatus>('/api/system/ops/retention-status')

  const getOpsReadiness = () =>
    apiFetch<OpsReadinessStatus>('/api/system/ops/readiness')

  return { getCurrencySyncStatus, getRetentionStatus, getOpsReadiness }
}
