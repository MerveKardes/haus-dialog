import { useEffect, useState } from 'react'
import { isAxiosError } from 'axios'
import { useTranslation } from 'react-i18next'
import { MapPin } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { getTicket, updateTicketStatus } from '../../api/tickets'
import {
  TICKET_STATUSES,
  type Ticket,
  type TicketStatus,
} from '../../types/ticket'
import StatusBadge from '../../components/StatusBadge'
import { formatDate } from '../../utils/format'
import './TicketDetailPage.css'

function TicketDetailPage() {
  const { t, i18n } = useTranslation()
  const { id } = useParams<{ id: string }>()

  const [ticket, setTicket] = useState<Ticket | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [notFound, setNotFound] = useState(false)

  const [newStatus, setNewStatus] = useState<TicketStatus>('OPEN')
  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState(false)

  useEffect(() => {
    let ignore = false

    async function fetchTicket() {
      setLoading(true)
      setError(false)
      setNotFound(false)

      if (!id || Number.isNaN(Number(id))) {
        setNotFound(true)
        setLoading(false)
        return
      }

      try {
        const data = await getTicket(Number(id))

        if (!ignore) {
          setTicket(data)
          setNewStatus(data.status)
        }
      } catch (err) {
        if (!ignore) {
          if (isAxiosError(err) && err.response?.status === 404) {
            setNotFound(true)
          } else {
            setError(true)
          }
        }
      } finally {
        if (!ignore) {
          setLoading(false)
        }
      }
    }

    void fetchTicket()

    return () => {
      ignore = true
    }
  }, [id])

  async function handleSave() {
    if (!ticket) return

    setSaving(true)
    setSaveError(false)

    try {
      const updated = await updateTicketStatus(ticket.id, newStatus)
      setTicket(updated)
      setNewStatus(updated.status)
      toast.success(t('ticketDetail.saved'))
    } catch {
      setSaveError(true)
    } finally {
      setSaving(false)
    }
  }

  const backLink = (
    <Link to="/meldungen" className="ticket-detail-back">
      {t('ticketDetail.back')}
    </Link>
  )

  if (loading || notFound || error || !ticket) {
    let message = t('common.error')
    if (loading) message = t('common.loading')
    else if (notFound) message = t('ticketDetail.notFound')

    return (
      <section className="card">
        {backLink}
        <p>{message}</p>
      </section>
    )
  }

  return (
    <section className="card">
      {backLink}

      <div className="ticket-detail-header">
        <h1>{ticket.title}</h1>
        <StatusBadge status={ticket.status} />
      </div>

      <p className="ticket-detail-meta">
        <MapPin size={14} aria-hidden="true" />
        {t(`ticketLocation.${ticket.location}`)} ·{' '}
        {t(`ticketCategory.${ticket.category}`)} ·{' '}
        {t('tickets.reportedOn', {
          date: formatDate(ticket.createdAt, i18n.resolvedLanguage ?? 'de'),
        })}
      </p>

      <div className="ticket-detail-description">
        <h2>{t('ticketDetail.description')}</h2>
        <p>{ticket.description}</p>
      </div>

      <div className="ticket-detail-status">
        <label htmlFor="status">{t('ticketDetail.statusLabel')}</label>
        <select
          id="status"
          value={newStatus}
          onChange={(event) =>
            setNewStatus(event.target.value as TicketStatus)
          }
        >
          {TICKET_STATUSES.map((status) => (
            <option key={status} value={status}>
              {t(`ticketStatus.${status}`)}
            </option>
          ))}
        </select>

        <button
          type="button"
          className="button"
          disabled={saving || newStatus === ticket.status}
          onClick={() => {
            void handleSave()
          }}
        >
          {saving ? t('ticketDetail.saving') : t('ticketDetail.save')}
        </button>

        {saveError && <p className="ticket-detail-error">{t('common.error')}</p>}
      </div>
    </section>
  )
}

export default TicketDetailPage
