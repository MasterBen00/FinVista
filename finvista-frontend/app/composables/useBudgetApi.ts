import type { Budget, BudgetPayload, BudgetStatus, BudgetRecommendation } from '~/types/budget'

export const useBudgetApi = () => {
  const { apiFetch } = useApi()

  const listBudgets = (month?: number, year?: number) =>
    apiFetch<Budget[]>('/api/budgets', { query: { month, year } })
  const getBudgetStatus = (month?: number, year?: number) =>
    apiFetch<BudgetStatus[]>('/api/budgets/status', { query: { month, year } })
  const getBudgetRecommendations = () =>
    apiFetch<BudgetRecommendation[]>('/api/budgets/recommendations')
  const checkAlerts = (month?: number, year?: number) =>
    apiFetch<BudgetStatus[]>('/api/budgets/check-alerts', { method: 'POST', query: { month, year } })
  const createBudget = (payload: BudgetPayload) =>
    apiFetch<Budget>('/api/budgets', { method: 'POST', body: payload })
  const updateBudget = (id: string, payload: BudgetPayload) =>
    apiFetch<Budget>(`/api/budgets/${id}`, { method: 'PUT', body: payload })
  const deleteBudget = (id: string) =>
    apiFetch<void>(`/api/budgets/${id}`, { method: 'DELETE' })

  return { listBudgets, getBudgetStatus, getBudgetRecommendations, checkAlerts, createBudget, updateBudget, deleteBudget }
}
