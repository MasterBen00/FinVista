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

export interface ReportTemplate {
  key: string
  title: string
  description: string
  proOnly: boolean
}

export interface FreelancerMonthItem {
  month: number
  income: string
}

export interface FreelancerTaxSummary {
  year: number
  summaryCurrency: string
  freelanceIncome: string
  estimatedTaxReserve: string
  avgMonthlyFreelanceIncome: string
  monthly: FreelancerMonthItem[]
}

export type ReportScheduleFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY'

export interface ReportSchedule {
  id: string
  templateKey: string
  frequency: ReportScheduleFrequency
  timezone: string
  emailTo: string
  active: boolean
  nextRunAt: string
  createdAt: string
}
