import type { AppNotification } from '~/types/notification'

export const useNotificationApi = () => {
  const { apiFetch } = useApi()

  const listNotifications = () => apiFetch<AppNotification[]>('/api/notifications')
  const markNotificationRead = (id: string) =>
    apiFetch<void>(`/api/notifications/${id}/read`, { method: 'POST' })
  const sendEmailStub = (toEmail: string, subject: string, body: string) =>
    apiFetch<void>('/api/notifications/email-stub', { method: 'POST', body: { toEmail, subject, body } })

  return { listNotifications, markNotificationRead, sendEmailStub }
}
