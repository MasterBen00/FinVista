import type { ReferralSummary } from '~/types/referral'
import { useApi } from '~/composables/useApi'

export const useReferralApi = () => {
  const { apiFetch } = useApi()

  const getMyReferral = () => apiFetch<ReferralSummary>('/api/referrals/me')

  const claimReferral = (referralCode: string) =>
    apiFetch<ReferralSummary>('/api/referrals/claim', {
      method: 'POST',
      body: { referralCode }
    })

  return { getMyReferral, claimReferral }
}
