import type { ReportSummary } from '~/types/report'
import { useApi } from '~/composables/useApi'

interface ReportQuery {
  fromDate?: string
  toDate?: string
  month?: number
  year?: number
}

export const useReportApi = () => {
  const config = useRuntimeConfig()
  const { apiFetch } = useApi()
  const ssrHeaders = import.meta.server ? useRequestHeaders(['cookie']) : undefined

  const getSummary = (query: ReportQuery) =>
    apiFetch<ReportSummary>('/api/reports/summary', { query })

  const exportCsv = async (query: ReportQuery) => {
    const response = await $fetch.raw('/api/reports/export/csv', {
      baseURL: config.public.apiBaseUrl,
      credentials: 'include',
      query,
      responseType: 'blob',
      headers: {
        ...(ssrHeaders || {})
      }
    })
    return response._data as Blob
  }

  const exportPdf = async (query: ReportQuery) => {
    const response = await $fetch.raw('/api/reports/export/pdf', {
      baseURL: config.public.apiBaseUrl,
      credentials: 'include',
      query,
      responseType: 'blob',
      headers: {
        ...(ssrHeaders || {})
      }
    })
    return response._data as Blob
  }

  return { getSummary, exportCsv, exportPdf }
}
