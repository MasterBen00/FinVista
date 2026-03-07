type OfflineQueueMethod = 'POST' | 'PUT' | 'PATCH' | 'DELETE'

interface OfflineQueueItem {
  id: string
  path: string
  method: OfflineQueueMethod
  body?: any
  query?: Record<string, any>
  queuedAt: string
}

const OFFLINE_QUEUE_KEY = 'finvista_offline_queue_v1'

export const useOfflineSync = () => {
  const config = useRuntimeConfig()

  const getQueue = (): OfflineQueueItem[] => {
    if (!import.meta.client) return []
    try {
      const raw = localStorage.getItem(OFFLINE_QUEUE_KEY)
      return raw ? (JSON.parse(raw) as OfflineQueueItem[]) : []
    } catch {
      return []
    }
  }

  const setQueue = (queue: OfflineQueueItem[]) => {
    if (!import.meta.client) return
    localStorage.setItem(OFFLINE_QUEUE_KEY, JSON.stringify(queue.slice(-200)))
  }

  const enqueue = (item: Omit<OfflineQueueItem, 'id' | 'queuedAt'>) => {
    const queue = getQueue()
    queue.push({
      ...item,
      id: crypto.randomUUID(),
      queuedAt: new Date().toISOString()
    })
    setQueue(queue)
  }

  const size = () => getQueue().length

  const flush = async () => {
    if (!import.meta.client || !navigator.onLine) return 0
    const queue = getQueue()
    if (!queue.length) return 0

    const csrf = useCookie<string | null>('XSRF-TOKEN').value || ''
    let sent = 0
    while (queue.length > 0) {
      const current = queue[0]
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
      } catch {
        break
      }
    }
    setQueue(queue)
    return sent
  }

  return { enqueue, flush, size }
}
