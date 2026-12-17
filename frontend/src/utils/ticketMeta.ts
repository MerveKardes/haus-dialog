import type { TFunction } from 'i18next'
import type { Ticket } from '../types/ticket'
import { formatDate } from './format'

// e.g. "Haus 7 · Whg. 3B · Wohnung · Heizung · gemeldet am 24.11.2026"
export function ticketMeta(
  ticket: Ticket,
  t: TFunction,
  language: string,
  showApartment: boolean,
): string {
  const parts: string[] = []

  if (showApartment && ticket.buildingName && ticket.apartmentNumber) {
    parts.push(t('user.apartment', { building: ticket.buildingName, apartment: ticket.apartmentNumber }))
  }
  if (ticket.category !== 'PAYMENT') {
    parts.push(t(`ticketLocation.${ticket.location}`))
  }
  parts.push(t(`ticketCategory.${ticket.category}`))
  parts.push(t('tickets.reportedOn', { date: formatDate(ticket.createdAt, language) }))

  return parts.join(' · ')
}
