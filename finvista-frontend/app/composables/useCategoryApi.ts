import type { Category, CategoryPayload } from '~/types/category'
import type { TransactionType } from '~/types/transaction'
import { useApi } from '~/composables/useApi'

export const useCategoryApi = () => {
  const { apiFetch } = useApi()

  const listCategories = (type?: TransactionType) =>
    apiFetch<Category[]>('/api/categories', {
      query: type ? { type } : undefined
    })

  const createCategory = (payload: CategoryPayload) =>
    apiFetch<Category>('/api/categories', {
      method: 'POST',
      body: payload
    })

  const updateCategory = (id: string, payload: CategoryPayload) =>
    apiFetch<Category>(`/api/categories/${id}`, {
      method: 'PUT',
      body: payload
    })

  const deleteCategory = (id: string) =>
    apiFetch<void>(`/api/categories/${id}`, {
      method: 'DELETE'
    })

  return { listCategories, createCategory, updateCategory, deleteCategory }
}
