import type { Transaction } from '~/types/transaction'

export interface CategoryBreakdownItem {
  category: string
  amount: string
}

export interface MonthlyTrendItem {
  label: string
  income: string
  expense: string
}

export interface DashboardSummary {
  currentBalance: string
  monthIncome: string
  monthExpense: string
  savingsRate: string
  recentTransactions: Transaction[]
  categoryBreakdown: CategoryBreakdownItem[]
  monthlyTrend: MonthlyTrendItem[]
}
