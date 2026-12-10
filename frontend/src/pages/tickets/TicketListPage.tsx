import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { ChevronRight, MapPin, Plus } from 'lucide-react'
import { Link } from 'react-router-dom'
import { getTickets } from '../../api/tickets'
import StatusBadge from '../../components/StatusBadge'
import { useAuth } from '../../context/useAuth'
import { TICKET_STATUSES, type Ticket, type TicketStatus } from '../../types/ticket'
import { formatDate } from '../../utils/format'
import './TicketListPage.css'

function TicketListPage() {
  const { t, i18n } = useTranslation()
  const { role } = useAuth()

  const [tickets, setTickets] = useState<Ticket[]>([])
  const [status, setStatus] = useState<TicketStatus | undefined>(undefined)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  useEffect(() => {
    let ignore = false

    async function fetchTickets() {
      try {
        setLoading(true)
        setError(false)

        const data = await getTickets(status)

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
  }, [status])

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

      <div className="ticket-filter">
        <label htmlFor="status-filter">{t('tickets.filter')}</label>

        <select
          id="status-filter"
          value={status ?? ''}
          onChange={(event) => {
            setStatus(
              event.target.value === ''
                ? undefined
                : (event.target.value as TicketStatus),
            )
          }}
        >
          <option value="">{t('tickets.all')}</option>
          {TICKET_STATUSES.map((ticketStatus) => (
            <option key={ticketStatus} value={ticketStatus}>
              {t(`ticketStatus.${ticketStatus}`)}
            </option>
          ))}
        </select>
      </div>

      {loading && <p>{t('common.loading')}</p>}

      {error && <p>{t('common.error')}</p>}

      {!loading && !error && tickets.length === 0 && <p>{t('tickets.empty')}</p>}

      {!loading && !error && tickets.length > 0 && (
        <div className="ticket-list">
          {tickets.map((ticket) => (
            <article key={ticket.id} className="ticket-item">
              <div className="ticket-item-body">
                <h2>
                  <Link to={`/meldungen/${ticket.id}`}>{ticket.title}</Link>
                </h2>

                <p className="ticket-item-meta">
                  <MapPin size={14} aria-hidden="true" />
                  {t(`ticketLocation.${ticket.location}`)}
                  {' · '}
                  {t(`ticketCategory.${ticket.category}`)}
                  {' · '}
                  {t('tickets.reportedOn', {
                    date: formatDate(ticket.createdAt, i18n.resolvedLanguage ?? 'de'),
                  })}
                </p>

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

export default TicketListPage
