import type { Transaction, TransactionPageResponse, TransactionPayload, TransactionQuery } from '~/types/transaction'
import { useApi } from '~/composables/useApi'

export const useTransactionApi = () => {
  const { apiFetch } = useApi()

  const listTransactions = (query: TransactionQuery) =>
    apiFetch<TransactionPageResponse>('/api/transactions', {
      query
    })

  const createTransaction = (payload: TransactionPayload) =>
    apiFetch<Transaction>('/api/transactions', {
      method: 'POST',
      body: payload
    })

  const updateTransaction = (id: string, payload: TransactionPayload) =>
    apiFetch<Transaction>(`/api/transactions/${id}`, {
      method: 'PUT',
      body: payload
    })

  const deleteTransaction = (id: string) =>
    apiFetch<void>(`/api/transactions/${id}`, {
      method: 'DELETE'
    })

  return { listTransactions, createTransaction, updateTransaction, deleteTransaction }
}
