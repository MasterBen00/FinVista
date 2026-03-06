import type { SavingsGoal, SavingsGoalPayload } from '~/types/goal'

export const useGoalApi = () => {
  const { apiFetch } = useApi()

  const listGoals = () => apiFetch<SavingsGoal[]>('/api/goals')
  const createGoal = (payload: SavingsGoalPayload) =>
    apiFetch<SavingsGoal>('/api/goals', { method: 'POST', body: payload })
  const updateGoal = (id: string, payload: SavingsGoalPayload) =>
    apiFetch<SavingsGoal>(`/api/goals/${id}`, { method: 'PUT', body: payload })
  const contributeGoal = (id: string, amount: number) =>
    apiFetch<SavingsGoal>(`/api/goals/${id}/contribute`, { method: 'POST', body: { amount } })
  const deleteGoal = (id: string) =>
    apiFetch<void>(`/api/goals/${id}`, { method: 'DELETE' })

  return { listGoals, createGoal, updateGoal, contributeGoal, deleteGoal }
}
