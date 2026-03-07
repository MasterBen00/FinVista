import type {
  CompleteOnboardingPayload,
  OnboardingCompleteResponse,
  OnboardingStatus
} from '~/types/onboarding'
import { useApi } from '~/composables/useApi'

export const useOnboardingApi = () => {
  const { apiFetch } = useApi()

  const getStatus = () => apiFetch<OnboardingStatus>('/api/onboarding/status')

  const complete = (payload: CompleteOnboardingPayload) =>
    apiFetch<OnboardingCompleteResponse>('/api/onboarding/complete', {
      method: 'POST',
      body: payload
    })

  const seedSampleData = () =>
    apiFetch<OnboardingCompleteResponse>('/api/onboarding/sample-data', {
      method: 'POST'
    })

  return { getStatus, complete, seedSampleData }
}
