import {useAuthStore} from "../stores/auth";

export default defineNuxtRouteMiddleware(async () => {
  const authStore = useAuthStore()
  if (!authStore.user) {
    await authStore.fetchMe()
  }
  if (authStore.isAuthenticated) {
    return navigateTo(authStore.user?.onboardingCompleted ? '/dashboard' : '/onboarding')
  }
})
