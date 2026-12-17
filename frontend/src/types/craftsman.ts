import type { Trade } from './auth'

export type Craftsman = {
  id: number
  fullName: string
  companyName: string
  trade: Trade
}
