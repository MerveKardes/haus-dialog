export const ROLES = ['TENANT', 'MANAGER', 'CRAFTSMAN'] as const
export type Role = (typeof ROLES)[number]

export const TRADES = [
  'GLAZIER',
  'PLUMBER',
  'ELECTRICIAN',
  'HEATING',
  'CARETAKER',
  'OTHER',
] as const
export type Trade = (typeof TRADES)[number]

export type CurrentUser = {
  id: number
  email: string
  fullName: string
  role: Role
  apartmentId: number | null
  apartmentNumber: string | null
  buildingId: number | null
  buildingName: string | null
  companyName: string | null
  trade: Trade | null
}

export type LoginRequest = {
  email: string
  password: string
}
