import type {
  FreelancerTaxSummary,
  ReportSchedule,
  ReportScheduleFrequency,
  ReportSummary,
  ReportTemplate
} from '~/types/report'
import { useApi } from '~/composables/useApi'

interface ReportQuery {
  fromDate?: string
  toDate?: string
  month?: number
  year?: number
  transactionLimit?: number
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

  const getTemplates = () => apiFetch<ReportTemplate[]>('/api/reports/templates')

  const getFreelancerSummary = (year?: number) =>
    apiFetch<FreelancerTaxSummary>('/api/reports/freelancer/summary', {
      query: { year }
    })

  const listSchedules = () => apiFetch<ReportSchedule[]>('/api/reports/schedules')

  const createSchedule = (payload: {
    templateKey: string
    frequency: ReportScheduleFrequency
    timezone: string
    emailTo: string
  }) =>
    apiFetch<ReportSchedule>('/api/reports/schedules', {
      method: 'POST',
      body: payload
    })

  const deleteSchedule = (id: string) =>
    apiFetch<void>(`/api/reports/schedules/${id}`, {
      method: 'DELETE'
    })

  const toggleSchedule = (id: string, active: boolean) =>
    apiFetch<ReportSchedule>(`/api/reports/schedules/${id}/active`, {
      method: 'PUT',
      query: { active }
    })

  return {
    getSummary,
    exportCsv,
    exportPdf,
    getTemplates,
    getFreelancerSummary,
    listSchedules,
    createSchedule,
    deleteSchedule,
    toggleSchedule
  }
}
