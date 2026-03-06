import type { TransactionType } from './transaction'

export type RecurringFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY'

export interface RecurringItem {
  id: string
  type: TransactionType
  amount: number
  currency: string
  category: string
  description: string
  notes: string
  accountId: string | null
  toAccountId: string | null
  frequency: RecurringFrequency
  nextRunDate: string
  active: boolean
  lastRunAt: string | null
}

export interface RecurringPayload {
  type: TransactionType
  amount: number
  currency: string
  category: string
  description: string
  notes: string
  accountId: string | null
  toAccountId: string | null
  frequency: RecurringFrequency
  nextRunDate: string
  active: boolean
}
