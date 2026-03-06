export type HouseholdRole = 'OWNER' | 'MEMBER'

export interface HouseholdMember {
  userId: string
  email: string
  fullName: string
  role: HouseholdRole
  canViewTransactions: boolean
  canViewReports: boolean
  canViewBudgets: boolean
  joinedAt: string
}

export interface Household {
  id: string
  name: string
  ownerUserId: string
  createdAt: string
  members: HouseholdMember[]
}

export interface HouseholdBudgetStatus {
  category: string
  budgetAmount: string
  spentAmount: string
  remainingAmount: string
  spentPercent: number
  thresholdReached: boolean
  overBudget: boolean
}
