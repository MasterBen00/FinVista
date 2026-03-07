export default defineNuxtPlugin((nuxtApp) => {
  const { track } = useAnalytics()

  const sendPageView = (path: string) => {
    void track('page_view', { path })
  }

  nuxtApp.hook('app:mounted', () => {
    sendPageView(window.location.pathname)
    void track('app_opened', { online: navigator.onLine })
  })

  nuxtApp.$router.afterEach((to) => {
    sendPageView(to.path)
  })
})
