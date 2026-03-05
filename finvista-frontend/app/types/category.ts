import type { TransactionType } from '~/types/transaction'

export interface Category {
  id: string
  name: string
  type: TransactionType
  color: string
  icon: string
  isDefault: boolean
  createdAt: string
  updatedAt: string
}

export interface CategoryPayload {
  name: string
  type: TransactionType
  color: string
  icon: string
}
