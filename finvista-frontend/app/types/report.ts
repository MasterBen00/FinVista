import type { Transaction, TransactionType } from '~/types/transaction'

export interface ReportTypeTotal {
  type: TransactionType
  amount: string
}

export interface ReportCategoryTotal {
  category: string
  amount: string
}

export interface ReportSummary {
  fromDate: string
  toDate: string
  summaryCurrency: string
  totalIncome: string
  totalExpense: string
  netAmount: string
  savingsRate: string
  transactionCount: number
  totalsByType: ReportTypeTotal[]
  totalsByCategory: ReportCategoryTotal[]
  transactions: Transaction[]
}
