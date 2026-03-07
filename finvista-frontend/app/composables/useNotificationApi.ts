import type { AppNotification, NotificationPreference, NotificationType, PushSubscriptionRecord } from '~/types/notification'

export const useNotificationApi = () => {
  const { apiFetch } = useApi()

  const listNotifications = (query: { type?: NotificationType | 'ALL'; unreadOnly?: boolean } = {}) => {
    const q: Record<string, string | boolean> = {}
    if (query.type && query.type !== 'ALL') q.type = query.type
    if (query.unreadOnly) q.unreadOnly = true
    return apiFetch<AppNotification[]>('/api/notifications', { query: q })
  }

  const markNotificationRead = (id: string) =>
    apiFetch<void>(`/api/notifications/${id}/read`, { method: 'POST' })

  const unreadNotifications = () => apiFetch<AppNotification[]>('/api/notifications/unread')

  const sendEmail = (toEmail: string, subject: string, body: string) =>
    apiFetch<void>('/api/notifications/email/send', { method: 'POST', body: { toEmail, subject, body } })

  const getPreferences = () => apiFetch<NotificationPreference>('/api/notifications/preferences')

  const listPushSubscriptions = () => apiFetch<PushSubscriptionRecord[]>('/api/notifications/push-subscriptions')

  const subscribePush = (payload: { endpoint: string; p256dh: string; auth: string }) =>
    apiFetch<PushSubscriptionRecord>('/api/notifications/push-subscriptions', { method: 'POST', body: payload })

  const unsubscribePush = (endpoint: string) =>
    apiFetch<void>('/api/notifications/push-subscriptions', { method: 'DELETE', body: { endpoint } })

  const updatePreferences = (payload: NotificationPreference) =>
    apiFetch<NotificationPreference>('/api/notifications/preferences', { method: 'PUT', body: payload })

  return {
    listNotifications,
    markNotificationRead,
    unreadNotifications,
    sendEmail,
    getPreferences,
    updatePreferences,
    listPushSubscriptions,
    subscribePush,
    unsubscribePush
  }
}
