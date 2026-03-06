import type { AppNotification, NotificationPreference, NotificationType } from '~/types/notification'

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

  const sendEmail = (toEmail: string, subject: string, body: string) =>
    apiFetch<void>('/api/notifications/email/send', { method: 'POST', body: { toEmail, subject, body } })

  const getPreferences = () => apiFetch<NotificationPreference>('/api/notifications/preferences')

  const updatePreferences = (payload: NotificationPreference) =>
    apiFetch<NotificationPreference>('/api/notifications/preferences', { method: 'PUT', body: payload })

  return { listNotifications, markNotificationRead, sendEmail, getPreferences, updatePreferences }
}
