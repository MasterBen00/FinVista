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
  createdAt: string
}

export interface AuthResponse {
  user: UserProfile
  accessTokenExpiresAt: string
}

export interface ApiErrorResponse {
  message?: string
  detail?: string
  code?: string
  status?: number
}
