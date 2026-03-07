export interface InsightItem {
  title: string
  textEn: string
  textBn: string
  emoji: string
}

export interface InsightStatus {
  configuredProvider: string
  activeProvider: string
  failoverOrder: string[]
  supported: boolean
  healthy: boolean
  plan: 'FREE' | 'PRO'
  lastSuccessAt: string | null
  lastError: string | null
  cooldownSeconds: number
  maxRequestsPerWindow: number
  windowSeconds: number
  dailyLimit: number
}

export interface InsightAction {
  title: string
  textEn: string
  textBn: string
  priority: 'low' | 'medium' | 'high'
  route: string
}

export interface CashflowForecast {
  daysProjected: number
  currentBalance: string
  projectedBalance: string
  projectedIncome: string
  projectedExpense: string
  riskLevel: 'low' | 'medium' | 'high'
  notes: string[]
}

export interface InsightAnomaly {
  transactionId: string
  transactionDate: string
  category: string
  amount: string
  severity: 'medium' | 'high'
  reasonEn: string
  reasonBn: string
}
