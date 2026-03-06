import type { ApiErrorResponse } from '~/types/auth'

export const useApi = () => {
  const config = useRuntimeConfig()
  const ssrHeaders = import.meta.server ? useRequestHeaders(['cookie']) : undefined
  const unsafeMethods = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])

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
      baseURL: config.public.apiBaseUrl,
      credentials: 'include',
      headers: {
        ...(ssrHeaders || {})
      }
    })
    return csrfFromCookie()
  }

  const apiFetch = async <T>(path: string, options: Parameters<typeof $fetch<T>>[1] = {}): Promise<T> => {
    try {
      const method = String(options.method || 'GET').toUpperCase()
      const headers: Record<string, string> = {
        ...(ssrHeaders || {}),
        ...((options.headers as Record<string, string>) || {})
      }
      if (unsafeMethods.has(method)) {
        const csrfToken = await ensureCsrfToken()
        if (csrfToken) {
          headers['X-XSRF-TOKEN'] = csrfToken
        }
      }

      return await $fetch<T>(path, {
        baseURL: config.public.apiBaseUrl,
        credentials: 'include',
        ...options,
        headers
      })
    } catch (error: any) {
      const data = error?.data as ApiErrorResponse | undefined
      const message = data?.message || data?.detail || 'Request failed'
      throw new Error(message)
    }
  }

  return { apiFetch }
}
