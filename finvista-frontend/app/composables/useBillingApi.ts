import type { UserProfile } from '~/types/auth'
import { useApi } from '~/composables/useApi'

interface CheckoutSessionResponse {
  id: string
  provider: string
  requestedPlan: 'FREE' | 'PRO'
  amount: string
  currency: string
  checkoutUrl: string | null
  status: string
  expiresAt: string | null
}

export interface PricingPlan {
  plan: 'FREE' | 'PRO'
  monthlyPrice: string
  currency: string
  highlights: string[]
}

export const useBillingApi = () => {
  const { apiFetch } = useApi()

  const getPlan = () => apiFetch<UserProfile>('/api/billing/plan')
  const getPricing = () => apiFetch<PricingPlan[]>('/api/billing/pricing')
  const createCheckoutSession = () => apiFetch<CheckoutSessionResponse>('/api/billing/checkout-session', { method: 'POST', body: { plan: 'PRO' } })
  const simulateSuccess = (id: string) => apiFetch<UserProfile>(`/api/billing/checkout-session/${id}/simulate-success`, { method: 'POST' })
  const downgrade = () => apiFetch<UserProfile>('/api/billing/downgrade', { method: 'POST' })

  const upgrade = async (): Promise<UserProfile> => {
    const session = await createCheckoutSession()
    if (session.provider === 'mock') {
      return simulateSuccess(session.id)
    }
    if (process.client && session.checkoutUrl) {
      window.open(session.checkoutUrl, '_blank', 'noopener,noreferrer')
    }
    throw new Error('Checkout session created. Complete payment in provider checkout to activate Pro.')
  }

  return { getPlan, getPricing, createCheckoutSession, simulateSuccess, upgrade, downgrade }
}
