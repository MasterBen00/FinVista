export interface CurrencySyncStatus {
  enabled: boolean
  providerBaseUrl: string
  baseCurrency: string
  lastRateDate: string | null
  lastSuccessfulSyncAt: string | null
  lastError: string | null
}
