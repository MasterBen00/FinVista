export default defineNuxtRouteMiddleware(async () => {
  const authStore = useAuthStore()
  if (!authStore.isAuthenticated) {
    return navigateTo('/login')
  }
  if (!authStore.user?.role) {
    await authStore.fetchMe()
  }
  if (authStore.user?.role !== 'ADMIN') {
    return navigateTo('/dashboard')
  }
})
