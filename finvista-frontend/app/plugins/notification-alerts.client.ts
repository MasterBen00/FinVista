import type { AppNotification } from '~/types/notification'

const STORAGE_KEY = 'finvista_shown_notifications'
const MAX_TRACKED = 250

const readShownIds = (): string[] => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return []
    const parsed = JSON.parse(raw)
    return Array.isArray(parsed) ? parsed.filter((item) => typeof item === 'string') : []
  } catch {
    return []
  }
}

const writeShownIds = (ids: string[]) => {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(ids.slice(-MAX_TRACKED)))
}

const asBase64Url = (value: ArrayBuffer | null): string => {
  if (!value) return ''
  const bytes = new Uint8Array(value)
  let binary = ''
  for (const byte of bytes) binary += String.fromCharCode(byte)
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
}

export default defineNuxtPlugin(() => {
  const authStore = useAuthStore()
  const { unreadNotifications, subscribePush } = useNotificationApi()

  let timer: ReturnType<typeof setInterval> | null = null
  let running = false

  const showBrowserNotification = (item: AppNotification) => {
    if (Notification.permission !== 'granted') return
    const notif = new Notification(item.title, {
      body: item.message,
      tag: item.id,
      renotify: false
    })
    notif.onclick = () => {
      window.focus()
      void navigateTo('/notifications')
      notif.close()
    }
  }

  const syncPushSubscription = async () => {
    if (!('serviceWorker' in navigator) || !('PushManager' in window)) return
    try {
      const registration = await navigator.serviceWorker.ready
      const sub = await registration.pushManager.getSubscription()
      if (!sub) return
      const json = sub.toJSON()
      if (!json.endpoint || !json.keys?.p256dh || !json.keys?.auth) return
      await subscribePush({
        endpoint: json.endpoint,
        p256dh: json.keys.p256dh,
        auth: json.keys.auth
      })
    } catch {
      // no-op: unsupported browser or registration blocked
    }
  }

  const pollUnread = async () => {
    if (!authStore.user || !navigator.onLine || running) return
    running = true
    try {
      const unseen = await unreadNotifications()
      const shownIds = readShownIds()
      const seen = new Set(shownIds)
      let updated = false
      unseen
        .slice()
        .reverse()
        .forEach((item) => {
          if (seen.has(item.id)) return
          showBrowserNotification(item)
          shownIds.push(item.id)
          seen.add(item.id)
          updated = true
        })
      if (updated) writeShownIds(shownIds)
    } catch {
      // no-op
    } finally {
      running = false
    }
  }

  const start = () => {
    if (timer) return
    void syncPushSubscription()
    void pollUnread()
    timer = setInterval(() => {
      void pollUnread()
    }, 45_000)
  }

  const stop = () => {
    if (!timer) return
    clearInterval(timer)
    timer = null
  }

  watch(
    () => authStore.user?.id,
    (userId) => {
      if (userId) {
        start()
      } else {
        stop()
      }
    },
    { immediate: true }
  )

  window.addEventListener('online', () => {
    void pollUnread()
  })

  if ('serviceWorker' in navigator && 'PushManager' in window) {
    navigator.serviceWorker.ready
      .then(async (registration) => {
        let sub = await registration.pushManager.getSubscription()
        if (!sub && Notification.permission === 'granted') {
          try {
            sub = await registration.pushManager.subscribe({ userVisibleOnly: true })
          } catch {
            // no-op: subscription may require VAPID key
          }
        }
        if (sub) {
          const endpoint = sub.endpoint
          const p256dh = asBase64Url(sub.getKey('p256dh'))
          const auth = asBase64Url(sub.getKey('auth'))
          if (endpoint && p256dh && auth) {
            await subscribePush({ endpoint, p256dh, auth })
          }
        }
      })
      .catch(() => {
        // no-op
      })
  }
})
