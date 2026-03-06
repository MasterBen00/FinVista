import type { CurrencySyncStatus, RetentionStatus } from '~/types/system'
import { useApi } from '~/composables/useApi'

export const useSystemApi = () => {
  const { apiFetch } = useApi()

  const getCurrencySyncStatus = () =>
    apiFetch<CurrencySyncStatus>('/api/system/currency-sync/status')

  const getRetentionStatus = () =>
    apiFetch<RetentionStatus>('/api/system/ops/retention-status')

  return { getCurrencySyncStatus, getRetentionStatus }
}
