export const TICKET_STATUSES = ['OPEN', 'IN_PROGRESS', 'DONE'] as const
export type TicketStatus = (typeof TICKET_STATUSES)[number]

export const TICKET_CATEGORIES = [
  'WINDOWS_DOORS',
  'PLUMBING',
  'HEATING',
  'ELECTRICAL',
  'PAYMENT',
  'OTHER',
] as const
export type TicketCategory = (typeof TICKET_CATEGORIES)[number]

export const TICKET_LOCATIONS = [
  'APARTMENT',
  'GARAGE',
  'OUTDOOR',
  'KITA',
  'WASTE_AREA',
  'STAIRWELL',
  'ENTRANCE',
  'BASEMENT',
] as const
export type TicketLocation = (typeof TICKET_LOCATIONS)[number]

export type Ticket = {
  id: number
  title: string
  description: string
  category: TicketCategory
  location: TicketLocation
  status: TicketStatus
  createdAt: string
  updatedAt: string
}

export type CreateTicketRequest = {
  title: string
  description: string
  category: TicketCategory
  location: TicketLocation
}

export type UpdateTicketStatusRequest = {
  status: TicketStatus
}
