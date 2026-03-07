export type NotificationType = 'BUDGET_ALERT' | 'RECURRING_APPLIED' | 'SAVINGS_GOAL' | 'SYSTEM' | 'EMAIL'

export interface AppNotification {
  id: string
  type: NotificationType
  title: string
  message: string
  readAt: string | null
  createdAt: string
}

export interface NotificationPreference {
  budgetAlertEmail: boolean
  savingsGoalEmail: boolean
  recurringEmail: boolean
  systemEmail: boolean
}

export interface PushSubscriptionRecord {
  id: string
  endpoint: string
  active: boolean
  createdAt: string
  updatedAt: string
}
