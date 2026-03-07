export type TransactionType = 'INCOME' | 'EXPENSE' | 'TRANSFER'

export interface Transaction {
  id: string
  type: TransactionType
  amount: string
  currency: string
  category: string
  description: string | null
  notes: string | null
  receiptUrl: string | null
  fromAccount: string | null
  toAccount: string | null
  transactionDate: string
  createdAt: string
  updatedAt: string
}

export interface TransactionPageResponse {
  items: Transaction[]
  totalElements: number
  totalPages: number
  page: number
  size: number
}

export interface TransactionQuery {
  type?: TransactionType | ''
  category?: string
  dateFrom?: string
  dateTo?: string
  month?: number | null
  year?: number | null
  search?: string
  page?: number
  size?: number
}

export interface TransactionPayload {
  type: TransactionType
  amount: number
  currency: string
  category: string
  description?: string
  notes?: string
  receiptUrl?: string
  fromAccount?: string
  toAccount?: string
  transactionDate: string
}

export interface ReceiptUploadResponse {
  fileName: string
  url: string
  contentType: string
  size: number
}
