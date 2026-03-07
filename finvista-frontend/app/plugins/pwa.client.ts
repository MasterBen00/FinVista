export default defineNuxtPlugin(() => {
  const { flush } = useOfflineSync()

  const flushQueued = async () => {
    try {
      await flush()
    } catch {
      // noop
    }
  }

  if (navigator.onLine) {
    void flushQueued()
  }

  window.addEventListener('online', () => {
    void flushQueued()
  })

  setInterval(() => {
    if (navigator.onLine) {
      void flushQueued()
    }
  }, 60_000)

  if ('serviceWorker' in navigator && 'SyncManager' in window) {
    navigator.serviceWorker.ready
      .then((registration) => registration.sync.register('finvista-offline-sync'))
      .catch(() => {
        // noop
      })
  }
})
