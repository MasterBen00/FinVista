import type { Household, HouseholdBudgetStatus } from '~/types/household'
import type { TransactionPageResponse } from '~/types/transaction'
import type { ReportSummary } from '~/types/report'

export const useHouseholdApi = () => {
  const { apiFetch } = useApi()

  const listHouseholds = () => apiFetch<Household[]>('/api/households')
  const createHousehold = (name: string) =>
    apiFetch<Household>('/api/households', { method: 'POST', body: { name } })
  const addMember = (householdId: string, email: string) =>
    apiFetch<Household>(`/api/households/${householdId}/members`, { method: 'POST', body: { email } })
  const removeMember = (householdId: string, memberUserId: string) =>
    apiFetch<void>(`/api/households/${householdId}/members/${memberUserId}`, { method: 'DELETE' })
  const updateMemberPermissions = (
    householdId: string,
    memberUserId: string,
    payload: { canViewTransactions: boolean; canViewReports: boolean; canViewBudgets: boolean }
  ) => apiFetch<Household>(`/api/households/${householdId}/members/${memberUserId}/permissions`, { method: 'PUT', body: payload })
  const sharedTransactions = (householdId: string, query: { page?: number; size?: number; month?: number; year?: number } = {}) =>
    apiFetch<TransactionPageResponse>(`/api/households/${householdId}/shared/transactions`, { query })
  const sharedReportSummary = (
    householdId: string,
    query: { month?: number; year?: number; fromDate?: string; toDate?: string } = {}
  ) => apiFetch<ReportSummary>(`/api/households/${householdId}/shared/reports/summary`, { query })
  const sharedBudgetStatus = (householdId: string, query: { month?: number; year?: number } = {}) =>
    apiFetch<HouseholdBudgetStatus[]>(`/api/households/${householdId}/shared/budgets/status`, { query })

  return {
    listHouseholds,
    createHousehold,
    addMember,
    removeMember,
    updateMemberPermissions,
    sharedTransactions,
    sharedReportSummary,
    sharedBudgetStatus
  }
}
