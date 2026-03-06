export interface InsightItem {
  title: string
  textEn: string
  textBn: string
  emoji: string
}

export interface InsightStatus {
  provider: string
  supported: boolean
  healthy: boolean
  lastSuccessAt: string | null
  lastError: string | null
  cooldownSeconds: number
  maxRequestsPerWindow: number
  windowSeconds: number
}
