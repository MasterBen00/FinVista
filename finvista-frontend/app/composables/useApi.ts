import type { ApiErrorResponse } from '~/types/auth'

export const useApi = () => {
  const config = useRuntimeConfig()
  const ssrHeaders = import.meta.server ? useRequestHeaders(['cookie']) : undefined

  const apiFetch = async <T>(path: string, options: Parameters<typeof $fetch<T>>[1] = {}): Promise<T> => {
    try {
      return await $fetch<T>(path, {
        baseURL: config.public.apiBaseUrl,
        credentials: 'include',
        ...options,
        headers: {
          ...(ssrHeaders || {}),
          ...(options.headers || {})
        }
      })
    } catch (error: any) {
      const data = error?.data as ApiErrorResponse | undefined
      const message = data?.message || data?.detail || 'Request failed'
      throw new Error(message)
    }
  }

  return { apiFetch }
}
