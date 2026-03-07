export type SupportTicketPriority = 'LOW' | 'MEDIUM' | 'HIGH'
export type SupportTicketStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED'

export interface SupportTicket {
  id: string
  subject: string
  category: string
  message: string
  priority: SupportTicketPriority
  status: SupportTicketStatus
  adminNote: string | null
  resolvedAt: string | null
  createdAt: string
  updatedAt: string
}

export interface AdminSupportTicket extends SupportTicket {
  userId: string
  userEmail: string
  userName: string
}
