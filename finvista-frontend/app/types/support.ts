export type SupportTicketPriority = 'LOW' | 'MEDIUM' | 'HIGH'
export type SupportTicketStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED'
export type SupportMessageAuthorRole = 'USER' | 'ADMIN' | 'SYSTEM'

export interface SupportTicketMessage {
  id: string
  authorRole: SupportMessageAuthorRole
  authorName: string
  internal: boolean
  message: string
  createdAt: string
}

export interface SupportTicket {
  id: string
  subject: string
  category: string
  message: string
  priority: SupportTicketPriority
  status: SupportTicketStatus
  publicReply: string | null
  assignedAdminEmail: string | null
  tags: string[]
  messages: SupportTicketMessage[]
  resolvedAt: string | null
  firstResponseAt: string | null
  slaDueAt: string | null
  satisfactionRating: number | null
  satisfactionNote: string | null
  createdAt: string
  updatedAt: string
}

export interface AdminSupportTicket extends SupportTicket {
  userId: string
  userEmail: string
  userName: string
  internalNote: string | null
}
