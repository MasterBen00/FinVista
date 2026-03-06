export type AccountType = 'CASH' | 'BANK' | 'MOBILE_WALLET' | 'CARD' | 'OTHER'

export interface Account {
  id: string
  name: string
  type: AccountType
  currency: string
  openingBalance: number
  currentBalance: number
  isDefault: boolean
  createdAt: string
  updatedAt: string
}

export interface AccountPayload {
  name: string
  type: AccountType
  currency: string
  openingBalance: number
  isDefault: boolean
}
