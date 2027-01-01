import client from './client'
import type {
  AppointmentWindow,
  CreateTicketRequest,
  Ticket,
  TicketFilters,
  TicketStatus,
  UpdateTicketRequest,
} from '../types/ticket'

export async function getTickets(filters: TicketFilters = {}): Promise<Ticket[]> {
  const response = await client.get<Ticket[]>('/tickets', { params: filters })
  return response.data
}

export async function getTicket(id: number): Promise<Ticket> {
  const response = await client.get<Ticket>(`/tickets/${id}`)
  return response.data
}

export async function createTicket(request: CreateTicketRequest): Promise<Ticket> {
  const response = await client.post<Ticket>('/tickets', request)
  return response.data
}

export async function updateTicket(id: number, request: UpdateTicketRequest): Promise<Ticket> {
  const response = await client.put<Ticket>(`/tickets/${id}`, request)
  return response.data
}

export async function updateTicketStatus(
  id: number,
  status: TicketStatus,
  reason?: string,
): Promise<Ticket> {
  const response = await client.patch<Ticket>(`/tickets/${id}/status`, { status, reason })
  return response.data
}

export async function assignCraftsman(id: number, craftsmanId: number): Promise<Ticket> {
  const response = await client.patch<Ticket>(`/tickets/${id}/assignee`, { craftsmanId })
  return response.data
}

export async function proposeAppointments(
  id: number,
  proposals: AppointmentWindow[],
): Promise<Ticket> {
  const response = await client.put<Ticket>(`/tickets/${id}/appointment-proposals`, { proposals })
  return response.data
}

export async function pickAppointment(id: number, proposalId: number): Promise<Ticket> {
  const response = await client.patch<Ticket>(`/tickets/${id}/appointment`, { proposalId })
  return response.data
}
