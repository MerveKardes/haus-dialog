import client from './client'
import type {
  CreateTicketRequest,
  Ticket,
  TicketStatus,
} from '../types/ticket'

export async function getTickets(status?: TicketStatus): Promise<Ticket[]> {
  const response = await client.get<Ticket[]>('/tickets', { params: { status } })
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

export async function updateTicketStatus(id: number, status: TicketStatus): Promise<Ticket> {
  const response = await client.patch<Ticket>(`/tickets/${id}/status`, { status })
  return response.data
}
