import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { CalendarClock, CalendarPlus, ChevronRight, MapPin, Plus } from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import { getBuildings } from '../../api/buildings'
import { getTickets } from '../../api/tickets'
import StatusBadge from '../../components/StatusBadge'
import { useAuth } from '../../context/useAuth'
import type { Building } from '../../types/building'
import {
  TICKET_CATEGORIES,
  TICKET_LOCATIONS,
  TICKET_STATUSES,
  type Ticket,
} from '../../types/ticket'
import { formatAppointmentWindow } from '../../utils/format'
import { ticketMeta } from '../../utils/ticketMeta'
import './TicketListPage.css'

function readEnum<T extends string>(value: string | null, allowed: readonly T[]): T | undefined {
  return allowed.find((item) => item === value)
}

function tenantRank(ticket: Ticket): number {
  if (ticket.status === 'DONE') return 3
  if (ticket.status === 'IN_PROGRESS' && !ticket.appointmentFrom && ticket.proposals.length > 0) return 0
  if (ticket.status === 'IN_PROGRESS' && ticket.appointmentFrom) return 1
  return 2
}

function sortTenantTickets(tickets: Ticket[]): Ticket[] {
  return [...tickets].sort((a, b) => {
    const byRank = tenantRank(a) - tenantRank(b)
    if (byRank !== 0) return byRank
    if (a.appointmentFrom && b.appointmentFrom) {
      return Date.parse(a.appointmentFrom) - Date.parse(b.appointmentFrom)
    }
    return 0
  })
}

function readId(value: string | null): number | undefined {
  const id = Number(value)
  return value && Number.isInteger(id) ? id : undefined
}

function TicketListPage() {
  const { t, i18n } = useTranslation()
  const { role } = useAuth()
  const isManager = role === 'MANAGER'

  const [searchParams, setSearchParams] = useSearchParams()
  const status = readEnum(searchParams.get('status'), TICKET_STATUSES)
  const category = readEnum(searchParams.get('category'), TICKET_CATEGORIES)
  const location = readEnum(searchParams.get('location'), TICKET_LOCATIONS)
  const buildingId = readId(searchParams.get('buildingId'))
  const hasFilters = searchParams.size > 0

  const [tickets, setTickets] = useState<Ticket[]>([])
  const [buildings, setBuildings] = useState<Building[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  useEffect(() => {
    let ignore = false

    async function fetchTickets() {
      try {
        setLoading(true)
        setError(false)

        const data = await getTickets({ status, category, location, buildingId })

        if (!ignore) {
          setTickets(data)
        }
      } catch {
        if (!ignore) {
          setError(true)
        }
      } finally {
        if (!ignore) {
          setLoading(false)
        }
      }
    }

    void fetchTickets()

    return () => {
      ignore = true
    }
  }, [status, category, location, buildingId])

  useEffect(() => {
    if (!isManager) return
    let ignore = false

    getBuildings()
      .then((data) => {
        if (!ignore) setBuildings(data)
      })
      .catch(() => {
        if (!ignore) setBuildings([])
      })

    return () => {
      ignore = true
    }
  }, [isManager])

  function updateFilter(name: string, value: string) {
    setSearchParams(
      (params) => {
        if (value) {
          params.set(name, value)
        } else {
          params.delete(name)
        }
        return params
      },
      { replace: true },
    )
  }

  return (
    <section className="card">
      <div className="ticket-list-header">
        <h1>{t('tickets.title')}</h1>
        {role === 'TENANT' && (
          <Link to="/meldungen/neu" className="button">
            <Plus size={18} aria-hidden="true" />
            {t('tickets.new')}
          </Link>
        )}
      </div>

      <div className="ticket-filters">
        <div className="ticket-filter">
          <label htmlFor="status-filter">{t('tickets.statusFilter')}</label>
          <select
            id="status-filter"
            value={status ?? ''}
            onChange={(event) => updateFilter('status', event.target.value)}
          >
            <option value="">{t('tickets.all')}</option>
            {TICKET_STATUSES.map((ticketStatus) => (
              <option key={ticketStatus} value={ticketStatus}>
                {t(`ticketStatus.${ticketStatus}`)}
              </option>
            ))}
          </select>
        </div>

        {isManager && (
          <>
            <div className="ticket-filter">
              <label htmlFor="building-filter">{t('tickets.buildingFilter')}</label>
              <select
                id="building-filter"
                value={buildingId ?? ''}
                onChange={(event) => updateFilter('buildingId', event.target.value)}
              >
                <option value="">{t('tickets.all')}</option>
                {buildings.map((building) => (
                  <option key={building.id} value={building.id}>
                    {building.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="ticket-filter">
              <label htmlFor="location-filter">{t('tickets.locationFilter')}</label>
              <select
                id="location-filter"
                value={location ?? ''}
                onChange={(event) => updateFilter('location', event.target.value)}
              >
                <option value="">{t('tickets.all')}</option>
                {TICKET_LOCATIONS.map((ticketLocation) => (
                  <option key={ticketLocation} value={ticketLocation}>
                    {t(`ticketLocation.${ticketLocation}`)}
                  </option>
                ))}
              </select>
            </div>

            <div className="ticket-filter">
              <label htmlFor="category-filter">{t('tickets.categoryFilter')}</label>
              <select
                id="category-filter"
                value={category ?? ''}
                onChange={(event) => updateFilter('category', event.target.value)}
              >
                <option value="">{t('tickets.all')}</option>
                {TICKET_CATEGORIES.map((ticketCategory) => (
                  <option key={ticketCategory} value={ticketCategory}>
                    {t(`ticketCategory.${ticketCategory}`)}
                  </option>
                ))}
              </select>
            </div>

            {hasFilters && (
              <button
                type="button"
                className="button button-secondary ticket-filters-reset"
                onClick={() => setSearchParams({}, { replace: true })}
              >
                {t('tickets.resetFilters')}
              </button>
            )}
          </>
        )}
      </div>

      {loading && <p>{t('common.loading')}</p>}

      {error && <p>{t('common.error')}</p>}

      {!loading && !error && tickets.length === 0 && <p>{t('tickets.empty')}</p>}

      {!loading && !error && tickets.length > 0 && (
        <div className="ticket-list">
          {(role === 'TENANT' ? sortTenantTickets(tickets) : tickets).map((ticket) => (
            <article key={ticket.id} className="ticket-item">
              <div className="ticket-item-body">
                <h2>
                  <Link to={`/meldungen/${ticket.id}`} state={{ listSearch: searchParams.toString() }}>
                    {ticket.title}
                  </Link>
                </h2>

                <p className="ticket-item-meta">
                  <MapPin size={14} aria-hidden="true" />
                  {ticketMeta(ticket, t, i18n.resolvedLanguage ?? 'de', isManager)}
                </p>

                {isManager && ticket.category !== 'PAYMENT' && (
                  <p className="ticket-item-meta">
                    {ticket.assignee
                      ? t('tickets.craftsman', { company: ticket.assignee.companyName })
                      : t('tickets.noCraftsman')}
                  </p>
                )}

                {role === 'TENANT' && <TenantAppointmentLine ticket={ticket} />}

                <p className="ticket-item-description">{ticket.description}</p>
              </div>

              <StatusBadge status={ticket.status} />
              <ChevronRight className="ticket-item-chevron" size={20} aria-hidden="true" />
            </article>
          ))}
        </div>
      )}
    </section>
  )
}

function TenantAppointmentLine({ ticket }: { ticket: Ticket }) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'

  if (ticket.status !== 'IN_PROGRESS' || !ticket.assignee) return null

  if (ticket.appointmentFrom && ticket.appointmentTo) {
    return (
      <p className="ticket-item-appointment confirmed">
        <CalendarClock size={16} aria-hidden="true" />
        {t('ticketDetail.appointmentLine', {
          company: ticket.assignee.companyName,
          window: formatAppointmentWindow(ticket.appointmentFrom, ticket.appointmentTo, language),
        })}
      </p>
    )
  }

  if (ticket.proposals.length > 0) {
    return (
      <p className="ticket-item-appointment choose">
        <CalendarPlus size={16} aria-hidden="true" />
        {t('tickets.chooseAppointment', { count: ticket.proposals.length })}
      </p>
    )
  }

  return null
}

export default TicketListPage
