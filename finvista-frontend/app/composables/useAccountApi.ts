import type { Account, AccountPayload } from '~/types/account'

export const useAccountApi = () => {
  const { apiFetch } = useApi()

  const listAccounts = () => apiFetch<Account[]>('/api/accounts')
  const createAccount = (payload: AccountPayload) =>
    apiFetch<Account>('/api/accounts', { method: 'POST', body: payload })
  const updateAccount = (id: string, payload: AccountPayload) =>
    apiFetch<Account>(`/api/accounts/${id}`, { method: 'PUT', body: payload })
  const deleteAccount = (id: string) =>
    apiFetch<void>(`/api/accounts/${id}`, { method: 'DELETE' })

  return { listAccounts, createAccount, updateAccount, deleteAccount }
}
