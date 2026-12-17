import client from './client'
import type { TicketComment } from '../types/comment'

export async function getComments(ticketId: number): Promise<TicketComment[]> {
  const response = await client.get<TicketComment[]>(`/tickets/${ticketId}/comments`)
  return response.data
}

export async function addComment(ticketId: number, body: string): Promise<TicketComment> {
  const response = await client.post<TicketComment>(`/tickets/${ticketId}/comments`, { body })
  return response.data
}
