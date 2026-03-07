interface TrackOptions {
  pagePath?: string
}

const SESSION_KEY = 'finvista_analytics_session_id'

export const useAnalytics = () => {
  const { apiFetch } = useApi()

  const ensureSessionId = () => {
    if (!import.meta.client) return 'ssr'
    const existing = localStorage.getItem(SESSION_KEY)
    if (existing) return existing
    const created = crypto.randomUUID()
    localStorage.setItem(SESSION_KEY, created)
    return created
  }

  const track = async (eventName: string, properties?: Record<string, unknown>, options?: TrackOptions) => {
    try {
      await apiFetch('/api/system/analytics/events', {
        method: 'POST',
        body: {
          eventName,
          pagePath: options?.pagePath || (import.meta.client ? window.location.pathname : ''),
          sessionId: ensureSessionId(),
          properties: properties || {}
        }
      })
    } catch {
      // never block UX on analytics
    }
  }

  return { track }
}
