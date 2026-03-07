export default defineNuxtPlugin(() => {
  const config = useRuntimeConfig()
  const sent = new Set<string>()

  const report = async (payload: {
    message: string
    stack?: string
    url?: string
    userAgent?: string
    level?: string
  }) => {
    const fingerprint = `${payload.level || 'error'}|${payload.message}|${payload.url || ''}`
    if (sent.has(fingerprint)) return
    sent.add(fingerprint)
    try {
      await $fetch('/api/system/ops/client-errors', {
        baseURL: config.public.apiBaseUrl,
        method: 'POST',
        credentials: 'include',
        body: payload
      })
    } catch {
      // ignore reporting failures
    }
  }

  window.addEventListener('error', (event) => {
    report({
      message: event.message || 'Unhandled client error',
      stack: event.error?.stack,
      url: window.location.href,
      userAgent: navigator.userAgent,
      level: 'error'
    })
  })

  window.addEventListener('unhandledrejection', (event) => {
    const reason: any = event.reason
    report({
      message: reason?.message || String(reason || 'Unhandled promise rejection'),
      stack: reason?.stack,
      url: window.location.href,
      userAgent: navigator.userAgent,
      level: 'fatal'
    })
  })
})
