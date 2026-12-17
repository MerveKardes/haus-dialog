import type { Role } from './auth'

export type TicketComment = {
  id: number
  body: string
  createdAt: string
  authorId: number
  authorName: string
  authorRole: Role
}
