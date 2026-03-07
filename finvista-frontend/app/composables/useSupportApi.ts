import type { AdminPageResponse } from '~/composables/useAdminApi'
import type { AdminSupportTicket, SupportTicket, SupportTicketPriority, SupportTicketStatus } from '~/types/support'

export const useSupportApi = () => {
  const { apiFetch } = useApi()

  const getMyTickets = () =>
    apiFetch<SupportTicket[]>('/api/support/tickets')

  const createTicket = (payload: {
    subject: string
    category: string
    message: string
    priority: SupportTicketPriority
  }) =>
    apiFetch<SupportTicket>('/api/support/tickets', {
      method: 'POST',
      body: payload
    })

  const getAdminTickets = (query: { status?: SupportTicketStatus; page?: number; size?: number } = {}) =>
    apiFetch<AdminPageResponse<AdminSupportTicket>>('/api/admin/support-tickets', { query })

  const updateAdminTicket = (id: string, payload: { status: SupportTicketStatus; adminNote?: string }) =>
    apiFetch<AdminSupportTicket>(`/api/admin/support-tickets/${id}`, {
      method: 'PUT',
      body: payload
    })

  return { getMyTickets, createTicket, getAdminTickets, updateAdminTicket }
}
