export interface Budget {
  id: string
  category: string
  month: number
  year: number
  amount: number
  currency: string
  alertThresholdPercent: number
}

export interface BudgetStatus {
  budgetId: string
  category: string
  budgetAmount: number
  spentAmount: number
  remainingAmount: number
  spentPercent: number
  thresholdReached: boolean
  exceeded: boolean
}

export interface BudgetPayload {
  category: string
  month: number
  year: number
  amount: number
  currency: string
  alertThresholdPercent: number
}

export interface BudgetRecommendation {
  category: string
  suggestedAmount: number
  currency: string
  rationale: string
}
