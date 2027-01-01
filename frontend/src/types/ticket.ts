import type { Craftsman } from './craftsman'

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

export type AppointmentWindow = {
  appointmentFrom: string
  appointmentTo: string
}

export type AppointmentProposal = AppointmentWindow & {
  id: number
}

export type Ticket = {
  id: number
  title: string
  description: string
  category: TicketCategory
  location: TicketLocation
  status: TicketStatus
  buildingName: string | null
  apartmentNumber: string | null
  createdAt: string
  updatedAt: string
  assignee: Craftsman | null
  assignedAt: string | null
  doneAt: string | null
  appointmentFrom: string | null
  appointmentTo: string | null
  proposals: AppointmentProposal[]
}

export type TicketFilters = {
  status?: TicketStatus
  category?: TicketCategory
  location?: TicketLocation
  buildingId?: number
}

export type CreateTicketRequest = {
  title: string
  description: string
  category: TicketCategory
  location: TicketLocation
}

export type UpdateTicketRequest = CreateTicketRequest

export type UpdateTicketStatusRequest = {
  status: TicketStatus
}
