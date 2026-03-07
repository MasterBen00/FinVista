import type { AdminPageResponse } from '~/composables/useAdminApi'
import type { AdminSupportTicket, SupportTicket, SupportTicketPriority, SupportTicketStatus } from '~/types/support'

export const useSupportApi = () => {
  const { apiFetch } = useApi()

  const getMyTickets = (query: {
    status?: SupportTicketStatus
    search?: string
    page?: number
    size?: number
  } = {}) =>
    apiFetch<AdminPageResponse<SupportTicket>>('/api/support/tickets', { query })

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

  const addUserMessage = (id: string, payload: { message: string }) =>
    apiFetch<SupportTicket>(`/api/support/tickets/${id}/messages`, {
      method: 'POST',
      body: payload
    })

  const rateTicket = (id: string, payload: { rating: number; note?: string }) =>
    apiFetch<SupportTicket>(`/api/support/tickets/${id}/satisfaction`, {
      method: 'POST',
      body: payload
    })

  const getAdminTickets = (query: {
    status?: SupportTicketStatus
    priority?: SupportTicketPriority
    assignedEmail?: string
    search?: string
    page?: number
    size?: number
  } = {}) =>
    apiFetch<AdminPageResponse<AdminSupportTicket>>('/api/admin/support-tickets', { query })

  const updateAdminTicket = (id: string, payload: {
    status: SupportTicketStatus
    priority?: SupportTicketPriority
    assignedAdminEmail?: string
    tags?: string[]
    publicReply?: string
    internalNote?: string
  }) =>
    apiFetch<AdminSupportTicket>(`/api/admin/support-tickets/${id}`, {
      method: 'PUT',
      body: payload
    })

  const addAdminMessage = (id: string, payload: { message: string; internal?: boolean }) =>
    apiFetch<AdminSupportTicket>(`/api/admin/support-tickets/${id}/messages`, {
      method: 'POST',
      body: payload
    })

  return {
    getMyTickets,
    createTicket,
    addUserMessage,
    rateTicket,
    getAdminTickets,
    updateAdminTicket,
    addAdminMessage
  }
}
