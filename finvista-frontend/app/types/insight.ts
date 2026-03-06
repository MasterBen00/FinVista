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
