import type { CsvImportResponse } from '~/types/importer'

export const useImportApi = () => {
  const config = useRuntimeConfig()
  const { apiFetch } = useApi()

  const importCsv = async (type: 'GENERIC' | 'BKASH' | 'NAGAD', file: File) => {
    const form = new FormData()
    form.append('file', file)
    return await apiFetch<CsvImportResponse>('/api/import/csv', {
      method: 'POST',
      query: { type },
      body: form
    })
  }

  const downloadTemplate = async (type: 'GENERIC' | 'BKASH' | 'NAGAD') => {
    const response = await $fetch.raw('/api/import/templates/csv', {
      baseURL: config.public.apiBaseUrl,
      credentials: 'include',
      method: 'GET',
      query: { type }
    })
    return new Blob([response._data as BlobPart], { type: 'text/csv;charset=utf-8' })
  }

  return { importCsv, downloadTemplate }
}
