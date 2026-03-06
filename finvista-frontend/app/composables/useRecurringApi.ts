import type { RecurringItem, RecurringPayload } from '~/types/recurring'

export const useRecurringApi = () => {
  const { apiFetch } = useApi()

  const listRecurring = () => apiFetch<RecurringItem[]>('/api/recurring')
  const createRecurring = (payload: RecurringPayload) =>
    apiFetch<RecurringItem>('/api/recurring', { method: 'POST', body: payload })
  const updateRecurring = (id: string, payload: RecurringPayload) =>
    apiFetch<RecurringItem>(`/api/recurring/${id}`, { method: 'PUT', body: payload })
  const runDueRecurring = () => apiFetch<RecurringItem[]>('/api/recurring/run-due', { method: 'POST' })
  const deleteRecurring = (id: string) =>
    apiFetch<void>(`/api/recurring/${id}`, { method: 'DELETE' })

  return { listRecurring, createRecurring, updateRecurring, runDueRecurring, deleteRecurring }
}
