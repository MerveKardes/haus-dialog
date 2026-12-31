import type { TFunction } from 'i18next'
import type { Ticket } from '../../types/ticket'

export type AppointmentState = 'confirmed' | 'waiting' | 'missing'

export function appointmentState(ticket: Ticket): AppointmentState {
  if (ticket.appointmentFrom && ticket.appointmentTo) return 'confirmed'
  if (ticket.proposals.length > 0) return 'waiting'
  return 'missing'
}

// "Haus 7 · Whg. 3B" for an apartment, otherwise "Haus 12 · Eingang"
export function jobPlace(ticket: Ticket, t: TFunction): string {
  if (ticket.location === 'APARTMENT' && ticket.buildingName && ticket.apartmentNumber) {
    return t('user.apartment', { building: ticket.buildingName, apartment: ticket.apartmentNumber })
  }

  const parts: string[] = []
  if (ticket.buildingName) parts.push(ticket.buildingName)
  parts.push(t(`ticketLocation.${ticket.location}`))
  return parts.join(' · ')
}

const STATE_ORDER: Record<AppointmentState, number> = { confirmed: 0, waiting: 1, missing: 2 }

// Confirmed appointments first (earliest on top), then waiting, then missing.
export function sortOpenJobs(tickets: Ticket[]): Ticket[] {
  return [...tickets].sort((a, b) => {
    const byState = STATE_ORDER[appointmentState(a)] - STATE_ORDER[appointmentState(b)]
    if (byState !== 0) return byState
    if (a.appointmentFrom && b.appointmentFrom) {
      return Date.parse(a.appointmentFrom) - Date.parse(b.appointmentFrom)
    }
    return 0
  })
}

export function sortDoneJobs(tickets: Ticket[]): Ticket[] {
  return [...tickets].sort((a, b) => Date.parse(b.doneAt ?? '') - Date.parse(a.doneAt ?? ''))
}
