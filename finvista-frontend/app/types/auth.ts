export interface UserProfile {
  id: string
  email: string
  fullName: string
  defaultCurrency: string
  language: 'en' | 'bn'
  plan: 'FREE' | 'PRO'
  role: 'USER' | 'ADMIN'
  onboardingCompleted: boolean
  referralCode: string | null
  timezone: string
  weeklySummaryEmailEnabled: boolean
  nudgeOptIn: boolean
  createdAt: string
}

export interface AuthResponse {
  user: UserProfile
  accessTokenExpiresAt: string
}

export interface AuthSessionItem {
  id: string
  createdAt: string
  lastUsedAt: string | null
  expiresAt: string
  revokedAt: string | null
  rememberMe: boolean
  ipAddress: string | null
  userAgent: string | null
  current: boolean
}

export interface ApiErrorResponse {
  message?: string
  detail?: string
  code?: string
  status?: number
}
