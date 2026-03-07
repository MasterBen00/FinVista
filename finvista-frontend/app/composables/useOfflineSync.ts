type OfflineQueueMethod = 'POST' | 'PUT' | 'PATCH' | 'DELETE'

interface OfflineQueueItem {
  id: string
  path: string
  method: OfflineQueueMethod
  body?: any
  query?: Record<string, any>
  queuedAt: string
  retries: number
  nextAttemptAt?: string
  dedupeKey: string
  lastError?: string
  source?: string
}

const OFFLINE_QUEUE_KEY = 'finvista_offline_queue_v1'
const OFFLINE_FAILED_KEY = 'finvista_offline_failed_queue_v1'
const MAX_QUEUE = 200
const MAX_RETRIES = 5

export const useOfflineSync = () => {
  const config = useRuntimeConfig()
  const queueState = useState<OfflineQueueItem[]>('offline-sync-queue', () => [])
  const failedState = useState<OfflineQueueItem[]>('offline-sync-failed', () => [])

  const getQueue = (): OfflineQueueItem[] => {
    if (!import.meta.client) return []
    try {
      const raw = localStorage.getItem(OFFLINE_QUEUE_KEY)
      const queue = raw ? (JSON.parse(raw) as OfflineQueueItem[]) : []
      queueState.value = queue
      return queue
    } catch {
      queueState.value = []
      return []
    }
  }

  const setQueue = (queue: OfflineQueueItem[]) => {
    if (!import.meta.client) return
    const trimmed = queue.slice(-MAX_QUEUE)
    queueState.value = trimmed
    localStorage.setItem(OFFLINE_QUEUE_KEY, JSON.stringify(trimmed))
  }

  const getFailed = (): OfflineQueueItem[] => {
    if (!import.meta.client) return []
    try {
      const raw = localStorage.getItem(OFFLINE_FAILED_KEY)
      const failed = raw ? (JSON.parse(raw) as OfflineQueueItem[]) : []
      failedState.value = failed
      return failed
    } catch {
      failedState.value = []
      return []
    }
  }

  const setFailed = (queue: OfflineQueueItem[]) => {
    if (!import.meta.client) return
    const trimmed = queue.slice(-MAX_QUEUE)
    failedState.value = trimmed
    localStorage.setItem(OFFLINE_FAILED_KEY, JSON.stringify(trimmed))
  }

  const stableStringify = (value: unknown): string => {
    if (value === null || typeof value !== 'object') {
      return JSON.stringify(value)
    }
    if (Array.isArray(value)) {
      return '[' + value.map((entry) => stableStringify(entry)).join(',') + ']'
    }
    const obj = value as Record<string, unknown>
    const keys = Object.keys(obj).sort()
    return '{' + keys.map((key) => JSON.stringify(key) + ':' + stableStringify(obj[key])).join(',') + '}'
  }

  const buildDedupeKey = (item: Omit<OfflineQueueItem, 'id' | 'queuedAt' | 'retries' | 'dedupeKey'>): string => {
    const payload = [
      item.method,
      item.path,
      stableStringify(item.query || {}),
      stableStringify(item.body || {})
    ]
    return payload.join('|')
  }

  const enqueue = (item: Omit<OfflineQueueItem, 'id' | 'queuedAt' | 'retries' | 'dedupeKey'>) => {
    const queue = getQueue()
    const dedupeKey = buildDedupeKey(item)
    const duplicate = queue.find((entry) => entry.dedupeKey === dedupeKey)
    if (duplicate) return
    queue.push({
      ...item,
      id: crypto.randomUUID(),
      queuedAt: new Date().toISOString(),
      retries: 0,
      dedupeKey
    })
    setQueue(queue)
  }

  const size = () => queueState.value.length
  const failedSize = () => failedState.value.length
  const listFailed = () => failedState.value

  const flush = async () => {
    if (!import.meta.client || !navigator.onLine) return 0
    const queue = getQueue()
    const failed = getFailed()
    if (!queue.length) return 0

    const csrf = useCookie<string | null>('XSRF-TOKEN').value || ''
    let sent = 0
    while (queue.length > 0) {
      const current = queue[0]
      if (current.nextAttemptAt && new Date(current.nextAttemptAt).getTime() > Date.now()) {
        queue.push(queue.shift() as OfflineQueueItem)
        break
      }
      try {
        await $fetch(current.path, {
          baseURL: config.public.apiBaseUrl,
          credentials: 'include',
          method: current.method,
          body: current.body,
          query: current.query,
            headers: csrf ? { 'X-XSRF-TOKEN': csrf } : undefined
        })
        queue.shift()
        sent++
      } catch (error: any) {
        const status = Number(error?.status || error?.response?.status || error?.data?.status || 0)
        current.retries = (current.retries || 0) + 1
        current.lastError = error?.data?.message || error?.message || 'sync_failed'
        if (status === 409 || current.retries >= MAX_RETRIES) {
          failed.push({
            ...current,
            nextAttemptAt: undefined
          })
          queue.shift()
          continue
        }
        const waitMs = Math.min(30_000, 1_000 * 2 ** Math.max(0, current.retries - 1))
        current.nextAttemptAt = new Date(Date.now() + waitMs).toISOString()
        queue[0] = current
        break
      }
    }
    setQueue(queue)
    setFailed(failed)
    return sent
  }

  const requeueFailed = (id: string) => {
    const failed = getFailed()
    const queue = getQueue()
    const index = failed.findIndex((item) => item.id === id)
    if (index < 0) return
    const [item] = failed.splice(index, 1)
    queue.push({
      ...item,
      id: crypto.randomUUID(),
      queuedAt: new Date().toISOString(),
      retries: 0,
      nextAttemptAt: undefined,
      lastError: undefined
    })
    setFailed(failed)
    setQueue(queue)
  }

  const clearFailed = () => {
    setFailed([])
  }

  if (import.meta.client && queueState.value.length === 0 && failedState.value.length === 0) {
    void getQueue()
    void getFailed()
  }

  return { enqueue, flush, size, failedSize, listFailed, requeueFailed, clearFailed }
}
