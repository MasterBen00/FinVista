import type { ApiErrorResponse } from '~/types/auth'

let refreshInFlight: Promise<void> | null = null

export const useApi = () => {
  const config = useRuntimeConfig()
  const resolveApiBaseUrl = () => {
    const configured = String(config.public.apiBaseUrl || '').trim()
    if (!import.meta.client) {
      return configured
    }
    try {
      const parsed = new URL(configured, window.location.origin)
      const isLocalConfiguredHost = parsed.hostname === 'localhost' || parsed.hostname === '127.0.0.1'
      const isLocalBrowserHost = window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1'
      if (isLocalConfiguredHost && isLocalBrowserHost && parsed.hostname !== window.location.hostname) {
        parsed.hostname = window.location.hostname
      }
      return parsed.toString().replace(/\/$/, '')
    } catch {
      return configured
    }
  }
  const apiBaseUrl = resolveApiBaseUrl()
  const ssrHeaders = import.meta.server ? useRequestHeaders(['cookie']) : undefined
  const unsafeMethods = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])
  const offlineSync = import.meta.client ? useOfflineSync() : null
  const queuedMessage = 'You are offline. Action queued and will sync automatically.'

  const csrfFromCookie = () => {
    if (import.meta.client) {
      return useCookie<string | null>('XSRF-TOKEN').value || ''
    }
    const cookieHeader = ssrHeaders?.cookie || ''
    const match = cookieHeader.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/)
    return match ? decodeURIComponent(match[1]) : ''
  }

  const ensureCsrfToken = async () => {
    const existing = csrfFromCookie()
    if (existing) return existing
    await $fetch('/api/auth/csrf', {
      baseURL: apiBaseUrl,
      credentials: 'include',
      headers: {
        ...(ssrHeaders || {})
      }
    })
    return csrfFromCookie()
  }

  const statusCodeOf = (error: any) =>
    Number(error?.statusCode || error?.status || error?.response?.status || 0)
  const errorCodeOf = (error: any) =>
    String(error?.data?.code || '')

  const shouldSkipRefresh = (path: string) =>
    path.startsWith('/api/auth/login') ||
    path.startsWith('/api/auth/register') ||
    path.startsWith('/api/auth/refresh') ||
    path.startsWith('/api/auth/logout')

  const refreshAccessToken = async (): Promise<void> => {
    if (refreshInFlight) {
      return refreshInFlight
    }
    refreshInFlight = (async () => {
      const headers: Record<string, string> = {
        ...(ssrHeaders || {})
      }
      const csrfToken = await ensureCsrfToken()
      if (csrfToken) {
        headers['X-XSRF-TOKEN'] = csrfToken
      }
      await $fetch('/api/auth/refresh', {
        baseURL: apiBaseUrl,
        method: 'POST',
        credentials: 'include',
        headers
      })
    })()
      .finally(() => {
        refreshInFlight = null
      })
    return refreshInFlight
  }

  const apiFetch = async <T>(path: string, options: Parameters<typeof $fetch<T>>[1] & { _authRetry?: boolean } = {}): Promise<T> => {
    const { _authRetry, ...fetchOptions } = options as any
    try {
      const method = String(fetchOptions.method || 'GET').toUpperCase()
      const headers: Record<string, string> = {
        ...(ssrHeaders || {}),
        ...((fetchOptions.headers as Record<string, string>) || {})
      }
      if (unsafeMethods.has(method)) {
        if (import.meta.client && !navigator.onLine && offlineSync) {
          offlineSync.enqueue({
            path,
            method: method as 'POST' | 'PUT' | 'PATCH' | 'DELETE',
            body: (fetchOptions as any).body,
            query: (fetchOptions as any).query
          })
          throw new Error(queuedMessage)
        }
        const csrfToken = await ensureCsrfToken()
        if (csrfToken) {
          headers['X-XSRF-TOKEN'] = csrfToken
        }
      }

      return await $fetch<T>(path, {
        baseURL: apiBaseUrl,
        credentials: 'include',
        ...fetchOptions,
        headers
      })
    } catch (error: any) {
      if (error?.message === queuedMessage) {
        throw error
      }
      const code = statusCodeOf(error)
      const errorCode = errorCodeOf(error)
      const authFailure = code === 401 || code === 403 || errorCode === 'UNAUTHORIZED' || errorCode === 'INVALID_TOKEN' || errorCode === 'STALE_REFRESH_TOKEN'
      if (authFailure && !_authRetry && !shouldSkipRefresh(path)) {
        try {
          await refreshAccessToken()
          return await apiFetch<T>(path, {
            ...(fetchOptions as any),
            _authRetry: true
          })
        } catch (refreshError: any) {
          const refreshCode = statusCodeOf(refreshError)
          const refreshErrorCode = errorCodeOf(refreshError)
          const refreshAuthFailure = refreshCode === 401 || refreshCode === 403 || refreshErrorCode === 'UNAUTHORIZED' || refreshErrorCode === 'INVALID_TOKEN'
          if (refreshAuthFailure) {
            try {
              // Re-issue CSRF token then retry once more to tolerate edge auth/CSRF timing.
              await $fetch('/api/auth/csrf', {
                baseURL: apiBaseUrl,
                credentials: 'include',
                headers: {
                  ...(ssrHeaders || {})
                }
              })
              await new Promise((resolve) => setTimeout(resolve, 120))
              await refreshAccessToken()
              return await apiFetch<T>(path, {
                ...(fetchOptions as any),
                _authRetry: true
              })
            } catch {
              // continue with original error mapping below
            }
          }
        }
      }

      const method = String(fetchOptions.method || 'GET').toUpperCase()
      if (import.meta.client && unsafeMethods.has(method) && offlineSync && !navigator.onLine) {
        offlineSync.enqueue({
          path,
          method: method as 'POST' | 'PUT' | 'PATCH' | 'DELETE',
          body: (fetchOptions as any).body,
          query: (fetchOptions as any).query
        })
        throw new Error(queuedMessage)
      }
      const data = error?.data as ApiErrorResponse | undefined
      const message = data?.message || data?.detail || 'Request failed'
      throw new Error(message)
    }
  }

  return { apiFetch }
}
