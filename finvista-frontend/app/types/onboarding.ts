export interface OnboardingStatus {
  completed: boolean
  hasTransactions: boolean
  hasBudgets: boolean
  hasCustomCategories: boolean
  sampleDataAvailable: boolean
}

export interface OnboardingBudgetItem {
  category: string
  type: 'EXPENSE' | 'INCOME' | 'TRANSFER'
  amount: number
  alertThresholdPercent?: number
}

export interface CompleteOnboardingPayload {
  fullName?: string
  defaultCurrency?: string
  language?: 'en' | 'bn'
  seedSampleData: boolean
  budgets: OnboardingBudgetItem[]
}

export interface OnboardingCompleteResponse {
  completed: boolean
  completedAt: string
  sampleDataSeeded: boolean
  budgetsCreated: number
}
