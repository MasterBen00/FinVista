import type { CurrencySyncStatus } from '~/types/system'
import { useApi } from '~/composables/useApi'

export const useSystemApi = () => {
  const { apiFetch } = useApi()

  const getCurrencySyncStatus = () =>
    apiFetch<CurrencySyncStatus>('/api/system/currency-sync/status')

  return { getCurrencySyncStatus }
}
