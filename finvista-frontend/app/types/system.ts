export interface CurrencySyncStatus {
  enabled: boolean
  providerBaseUrl: string
  baseCurrency: string
  lastRateDate: string | null
  lastSuccessfulSyncAt: string | null
  lastError: string | null
}

export interface RetentionStatus {
  auditLogRetentionDays: number
  webhookRetentionDays: number
  emailDeliveryRetentionDays: number
  passwordResetRetentionDays: number
  backupPolicy: string
}

export interface OpsReadinessStatus {
  environment: string
  release: string
  alertsEnabled: boolean
  adminEmailsConfigured: boolean
  slackWebhookConfigured: boolean
  authRefreshFailuresLastHour: number
  authRefreshSuccessLastHour: number
}
