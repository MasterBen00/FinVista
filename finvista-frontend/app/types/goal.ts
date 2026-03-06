export type SavingsGoalStatus = 'ACTIVE' | 'COMPLETED' | 'PAUSED'

export interface SavingsGoal {
  id: string
  name: string
  targetAmount: number
  currentAmount: number
  currency: string
  targetDate: string | null
  status: SavingsGoalStatus
  progressPercent: number
}

export interface SavingsGoalPayload {
  name: string
  targetAmount: number
  currency: string
  targetDate: string | null
  status: SavingsGoalStatus
}
